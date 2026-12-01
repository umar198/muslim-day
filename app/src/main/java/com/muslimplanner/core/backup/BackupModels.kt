package com.muslimplanner.core.backup

import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * Versioned application content. The database layer owns the meaning of
 * [content]; this transport layer only guarantees that it is a valid JSON
 * object that has passed integrity and format checks.
 */
@Serializable
data class BackupPayload(
    val payloadVersion: Int,
    val schemaVersion: Int,
    val content: JsonObject,
)

/**
 * Portable backup file envelope. [checksum] is a SHA-256 digest of every other
 * field in this envelope, including the canonical form of [payload.content].
 */
@Serializable
data class BackupEnvelope(
    val format: String,
    val envelopeVersion: Int,
    val createdAtUtc: String,
    val checksumAlgorithm: String,
    val payload: BackupPayload,
    val checksum: String,
)

/** A backup document that is syntactically valid, version-compatible and verified. */
data class VerifiedBackup(
    val envelope: BackupEnvelope,
    val createdAt: Instant,
) {
    val content: JsonObject
        get() = envelope.payload.content
}

/** A verified backup whose generic content has also been decoded by a caller-owned serializer. */
data class DecodedBackup<T>(
    val verifiedBackup: VerifiedBackup,
    val snapshot: T,
)

sealed interface BackupResult<out T> {
    data class Success<T>(val value: T) : BackupResult<T>

    data class Failure(val error: BackupError) : BackupResult<Nothing>
}

/**
 * Errors deliberately contain a stable category instead of exposing parser or
 * storage exceptions to the UI. A presentation layer can map [userMessage] to
 * localized copy without needing to inspect an exception string.
 */
sealed interface BackupError {
    val userMessage: String

    data object EmptyDocument : BackupError {
        override val userMessage = "Файл резервной копии пуст."
    }

    data class DocumentTooLarge(val maximumBytes: Int) : BackupError {
        override val userMessage = "Файл резервной копии превышает допустимый размер."
    }

    data object InvalidUtf8 : BackupError {
        override val userMessage = "Файл резервной копии должен быть сохранён в UTF-8."
    }

    data object InvalidDocument : BackupError {
        override val userMessage = "Файл резервной копии имеет неверную структуру."
    }

    data class UnsupportedFormat(val actual: String) : BackupError {
        override val userMessage = "Этот файл не является резервной копией Muslim Daily Planner."
    }

    data class UnsupportedEnvelopeVersion(val actual: Int, val supported: Set<Int>) : BackupError {
        override val userMessage = "Версия формата резервной копии не поддерживается."
    }

    data class UnsupportedPayloadVersion(val actual: Int, val supported: Set<Int>) : BackupError {
        override val userMessage = "Версия содержимого резервной копии не поддерживается."
    }

    data class UnsupportedSchemaVersion(val actual: Int, val supported: Set<Int>) : BackupError {
        override val userMessage = "Схема данных резервной копии не поддерживается."
    }

    data object InvalidCreationDate : BackupError {
        override val userMessage = "Дата создания резервной копии указана неверно."
    }

    data object CreationDateInFuture : BackupError {
        override val userMessage = "Дата создания резервной копии существенно опережает текущее время."
    }

    data class UnsupportedChecksumAlgorithm(val actual: String) : BackupError {
        override val userMessage = "Алгоритм проверки целостности не поддерживается."
    }

    data object InvalidChecksum : BackupError {
        override val userMessage = "В файле отсутствует корректная контрольная сумма."
    }

    data object ChecksumMismatch : BackupError {
        override val userMessage = "Проверка целостности не пройдена: файл повреждён или был изменён."
    }

    data object ContentMustBeJsonObject : BackupError {
        override val userMessage = "Содержимое резервной копии должно быть объектом JSON."
    }

    data class InvalidContent(val reason: String) : BackupError {
        override val userMessage = "Содержимое резервной копии не прошло проверку."
    }

    data object ContentEncodingFailed : BackupError {
        override val userMessage = "Не удалось подготовить данные для резервной копии."
    }

    data object ContentDecodingFailed : BackupError {
        override val userMessage = "Содержимое резервной копии не соответствует ожидаемым данным."
    }

    data class ContentRejected(val reason: String) : BackupError {
        override val userMessage = "Содержимое резервной копии не прошло проверку данных."
    }
}

/**
 * Import limits and compatibility policy. Adapters can widen the supported
 * schema set during a deliberate, tested migration rather than silently
 * accepting an unknown backup.
 */
data class BackupValidationPolicy(
    val supportedEnvelopeVersions: Set<Int> = setOf(BackupFormat.CURRENT_ENVELOPE_VERSION),
    val supportedPayloadVersions: Set<Int> = setOf(BackupFormat.CURRENT_PAYLOAD_VERSION),
    val supportedSchemaVersions: Set<Int> = setOf(BackupFormat.CURRENT_SCHEMA_VERSION),
    val maximumDocumentBytes: Int = 30 * 1024 * 1024,
    val maximumFutureClockSkew: Duration = Duration.ofMinutes(10),
) {
    init {
        require(supportedEnvelopeVersions.isNotEmpty() && supportedEnvelopeVersions.all { it > 0 })
        require(supportedPayloadVersions.isNotEmpty() && supportedPayloadVersions.all { it > 0 })
        require(supportedSchemaVersions.isNotEmpty() && supportedSchemaVersions.all { it > 0 })
        require(maximumDocumentBytes > 0)
        require(!maximumFutureClockSkew.isNegative)
    }
}

/**
 * Optional domain-level validation performed after a verified document has
 * been decoded. It is intentionally pure: restoring into Room is owned by a
 * separate adapter that can wrap its writes in one transaction.
 */
fun interface BackupSnapshotValidator<T> {
    /** Return a human-readable validation reason, or null if the snapshot is valid. */
    fun validate(snapshot: T): String?
}
