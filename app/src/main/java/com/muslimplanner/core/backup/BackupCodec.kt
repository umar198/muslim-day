package com.muslimplanner.core.backup

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Clock
import java.time.DateTimeException
import java.time.Instant
import java.util.Locale
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement

/**
 * Pure encoder/decoder for the portable backup document.
 *
 * This class never opens a database, writes a file, or applies a restore. A
 * database-specific adapter should build a serializable snapshot, call
 * [export], and only apply a successfully [decode]d snapshot in a Room
 * transaction. That separation ensures malformed imports cannot partially
 * mutate local data.
 */
class BackupCodec(
    private val clock: Clock = Clock.systemUTC(),
    private val policy: BackupValidationPolicy = BackupValidationPolicy(),
    private val json: Json = DEFAULT_JSON,
) {
    /** Creates a backup from an already serialized, database-independent JSON object. */
    fun export(
        content: JsonObject,
        schemaVersion: Int = BackupFormat.CURRENT_SCHEMA_VERSION,
        createdAt: Instant = clock.instant(),
    ): BackupResult<ByteArray> {
        if (schemaVersion !in policy.supportedSchemaVersions) {
            return BackupResult.Failure(
                BackupError.UnsupportedSchemaVersion(schemaVersion, policy.supportedSchemaVersions),
            )
        }

        validateContent(content)?.let { return BackupResult.Failure(it) }

        val canonicalContent = canonicalize(content) as JsonObject
        val unsignedEnvelope = BackupEnvelope(
            format = BackupFormat.FORMAT_ID,
            envelopeVersion = BackupFormat.CURRENT_ENVELOPE_VERSION,
            createdAtUtc = createdAt.toString(),
            checksumAlgorithm = BackupFormat.CHECKSUM_ALGORITHM,
            payload = BackupPayload(
                payloadVersion = BackupFormat.CURRENT_PAYLOAD_VERSION,
                schemaVersion = schemaVersion,
                content = canonicalContent,
            ),
            checksum = "",
        )
        val completeEnvelope = unsignedEnvelope.copy(checksum = checksumFor(unsignedEnvelope))
        val bytes = try {
            json.encodeToString(BackupEnvelope.serializer(), completeEnvelope)
                .toByteArray(StandardCharsets.UTF_8)
        } catch (_: Exception) {
            return BackupResult.Failure(BackupError.ContentEncodingFailed)
        }

        return if (bytes.size > policy.maximumDocumentBytes) {
            BackupResult.Failure(BackupError.DocumentTooLarge(policy.maximumDocumentBytes))
        } else {
            BackupResult.Success(bytes)
        }
    }

    /**
     * Convenience overload for a future Room snapshot DTO. The DTO must encode
     * to a JSON object so the envelope always has a named, extensible root.
     */
    fun <T> export(
        snapshot: T,
        serializer: KSerializer<T>,
        schemaVersion: Int = BackupFormat.CURRENT_SCHEMA_VERSION,
        createdAt: Instant = clock.instant(),
    ): BackupResult<ByteArray> {
        val content = try {
            json.encodeToJsonElement(serializer, snapshot)
        } catch (_: Exception) {
            return BackupResult.Failure(BackupError.ContentEncodingFailed)
        }

        return export(
            content = content as? JsonObject
                ?: return BackupResult.Failure(BackupError.ContentMustBeJsonObject),
            schemaVersion = schemaVersion,
            createdAt = createdAt,
        )
    }

    /**
     * Verifies a document without performing a restore. Callers may show a
     * preview, request confirmation, or pass the result to [decode].
     */
    fun read(document: ByteArray): BackupResult<VerifiedBackup> {
        if (document.isEmpty()) return BackupResult.Failure(BackupError.EmptyDocument)
        if (document.size > policy.maximumDocumentBytes) {
            return BackupResult.Failure(BackupError.DocumentTooLarge(policy.maximumDocumentBytes))
        }

        val text = decodeUtf8(document)
            ?: return BackupResult.Failure(BackupError.InvalidUtf8)
        val envelope = try {
            json.decodeFromString(BackupEnvelope.serializer(), text)
        } catch (_: Exception) {
            return BackupResult.Failure(BackupError.InvalidDocument)
        }

        return validateEnvelope(envelope)
    }

    /**
     * Verifies then converts the backup's generic content into a caller-owned
     * DTO. [validator] is pure and runs before any database adapter can apply
     * the snapshot.
     */
    fun <T> decode(
        document: ByteArray,
        serializer: KSerializer<T>,
        validator: BackupSnapshotValidator<T> = BackupSnapshotValidator { null },
    ): BackupResult<DecodedBackup<T>> {
        val verifiedResult = read(document)
        val verified = when (verifiedResult) {
            is BackupResult.Success -> verifiedResult.value
            is BackupResult.Failure -> return verifiedResult
        }

        val snapshot = try {
            json.decodeFromJsonElement(serializer, verified.content)
        } catch (_: Exception) {
            return BackupResult.Failure(BackupError.ContentDecodingFailed)
        }

        val rejectionReason = try {
            validator.validate(snapshot)
        } catch (_: Exception) {
            return BackupResult.Failure(BackupError.ContentRejected("validator failed"))
        }
        if (rejectionReason != null) {
            return BackupResult.Failure(BackupError.ContentRejected(rejectionReason))
        }

        return BackupResult.Success(DecodedBackup(verified, snapshot))
    }

    private fun validateEnvelope(envelope: BackupEnvelope): BackupResult<VerifiedBackup> {
        if (envelope.format != BackupFormat.FORMAT_ID) {
            return BackupResult.Failure(BackupError.UnsupportedFormat(envelope.format))
        }
        if (envelope.envelopeVersion !in policy.supportedEnvelopeVersions) {
            return BackupResult.Failure(
                BackupError.UnsupportedEnvelopeVersion(
                    envelope.envelopeVersion,
                    policy.supportedEnvelopeVersions,
                ),
            )
        }
        if (envelope.payload.payloadVersion !in policy.supportedPayloadVersions) {
            return BackupResult.Failure(
                BackupError.UnsupportedPayloadVersion(
                    envelope.payload.payloadVersion,
                    policy.supportedPayloadVersions,
                ),
            )
        }
        if (envelope.payload.schemaVersion !in policy.supportedSchemaVersions) {
            return BackupResult.Failure(
                BackupError.UnsupportedSchemaVersion(
                    envelope.payload.schemaVersion,
                    policy.supportedSchemaVersions,
                ),
            )
        }
        if (envelope.checksumAlgorithm != BackupFormat.CHECKSUM_ALGORITHM) {
            return BackupResult.Failure(
                BackupError.UnsupportedChecksumAlgorithm(envelope.checksumAlgorithm),
            )
        }

        val createdAt = parseUtcInstant(envelope.createdAtUtc)
            ?: return BackupResult.Failure(BackupError.InvalidCreationDate)
        if (createdAt.isAfter(clock.instant().plus(policy.maximumFutureClockSkew))) {
            return BackupResult.Failure(BackupError.CreationDateInFuture)
        }
        if (!SHA_256_HEX.matches(envelope.checksum)) {
            return BackupResult.Failure(BackupError.InvalidChecksum)
        }

        val expectedChecksum = checksumFor(envelope)
        val checksumMatches = MessageDigest.isEqual(
            envelope.checksum.lowercase(Locale.ROOT).toByteArray(StandardCharsets.US_ASCII),
            expectedChecksum.toByteArray(StandardCharsets.US_ASCII),
        )
        if (!checksumMatches) return BackupResult.Failure(BackupError.ChecksumMismatch)

        validateContent(envelope.payload.content)?.let { return BackupResult.Failure(it) }
        return BackupResult.Success(VerifiedBackup(envelope, createdAt))
    }

    private fun parseUtcInstant(value: String): Instant? {
        if (!value.endsWith("Z")) return null
        return try {
            Instant.parse(value)
        } catch (_: DateTimeException) {
            null
        }
    }

    private fun checksumFor(envelope: BackupEnvelope): String {
        val material = BackupIntegrityMaterial(
            format = envelope.format,
            envelopeVersion = envelope.envelopeVersion,
            createdAtUtc = envelope.createdAtUtc,
            checksumAlgorithm = envelope.checksumAlgorithm,
            payload = envelope.payload.copy(content = canonicalize(envelope.payload.content) as JsonObject),
        )
        val canonicalDocument = json.encodeToString(BackupIntegrityMaterial.serializer(), material)
        val digest = MessageDigest.getInstance(BackupFormat.CHECKSUM_ALGORITHM)
            .digest(canonicalDocument.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString(separator = "") { byte ->
            "%02x".format(Locale.ROOT, byte.toInt() and 0xff)
        }
    }

    private fun validateContent(content: JsonObject): BackupError? {
        val blankKey = firstBlankKey(content)
        return if (blankKey == null) {
            null
        } else {
            BackupError.InvalidContent("blank key at $blankKey")
        }
    }

    private fun firstBlankKey(element: JsonElement, path: String = "content"): String? = when (element) {
        is JsonObject -> element.entries.firstNotNullOfOrNull { (key, value) ->
            when {
                key.isBlank() -> "$path.<blank>"
                else -> firstBlankKey(value, "$path.$key")
            }
        }

        is JsonArray -> element.withIndex().firstNotNullOfOrNull { (index, value) ->
            firstBlankKey(value, "$path[$index]")
        }

        else -> null
    }

    private fun canonicalize(element: JsonElement): JsonElement = when (element) {
        is JsonObject -> JsonObject(
            element.entries
                .sortedBy { it.key }
                .associate { (key, value) -> key to canonicalize(value) },
        )

        is JsonArray -> JsonArray(element.map(::canonicalize))
        else -> element
    }

    private fun decodeUtf8(document: ByteArray): String? = try {
        StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(document))
            .toString()
    } catch (_: CharacterCodingException) {
        null
    }

    @Serializable
    private data class BackupIntegrityMaterial(
        val format: String,
        val envelopeVersion: Int,
        val createdAtUtc: String,
        val checksumAlgorithm: String,
        val payload: BackupPayload,
    )

    private companion object {
        private val SHA_256_HEX = Regex("^[0-9a-fA-F]{64}$")

        private val DEFAULT_JSON = Json {
            encodeDefaults = true
            ignoreUnknownKeys = false
            isLenient = false
            prettyPrint = false
        }
    }
}
