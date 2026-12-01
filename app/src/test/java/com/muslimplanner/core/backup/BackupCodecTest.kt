package com.muslimplanner.core.backup

import java.nio.charset.StandardCharsets
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val now = Instant.parse("2026-10-12T08:00:00Z")
    private val codec = BackupCodec(clock = Clock.fixed(now, ZoneOffset.UTC))

    @Test
    fun `read rejects a document whose protected content was changed`() {
        val exported = codec.export(sampleContent()).successValue()
        val tampered = exported.toString(StandardCharsets.UTF_8)
            .replace("original-value", "changed-value")
            .toByteArray(StandardCharsets.UTF_8)

        val result = codec.read(tampered)

        assertFailureIs<BackupError.ChecksumMismatch>(result)
    }

    @Test
    fun `read rejects an unsupported envelope version before a restore can start`() {
        val exported = codec.export(sampleContent()).successValue()
        val unsupportedVersion = exported.toString(StandardCharsets.UTF_8)
            .replace("\"envelopeVersion\":1", "\"envelopeVersion\":99")
            .toByteArray(StandardCharsets.UTF_8)

        val result = codec.read(unsupportedVersion)

        val error = failure(result)
        assertTrue(error is BackupError.UnsupportedEnvelopeVersion)
        assertEquals(99, (error as BackupError.UnsupportedEnvelopeVersion).actual)
    }

    @Test
    fun `export rejects an invalid payload object rather than creating a backup`() {
        val invalidContent = JsonObject(mapOf("" to JsonPrimitive("not allowed")))

        val result = codec.export(invalidContent)

        assertFailureIs<BackupError.InvalidContent>(result)
    }

    @Test
    fun `generic snapshot round trip decodes only after checksum validation`() {
        val source = TestSnapshot(title = "week", entries = listOf("prayer", "study"))

        val encoded = codec.export(source, TestSnapshot.serializer()).successValue()
        val decoded = codec.decode(encoded, TestSnapshot.serializer()).successValue()

        assertEquals(source, decoded.snapshot)
        assertEquals(BackupFormat.CURRENT_SCHEMA_VERSION, decoded.verifiedBackup.envelope.payload.schemaVersion)
    }

    private fun sampleContent(): JsonObject = JsonObject(
        mapOf("planner" to JsonObject(mapOf("note" to JsonPrimitive("original-value")))),
    )

    private fun <T> BackupResult<T>.successValue(): T {
        return when (this) {
            is BackupResult.Success -> value
            is BackupResult.Failure -> throw AssertionError("Expected a successful result, got $this")
        }
    }

    private fun failure(result: BackupResult<*>): BackupError {
        assertTrue("Expected a failed result, got $result", result is BackupResult.Failure)
        return (result as BackupResult.Failure).error
    }

    private inline fun <reified T : BackupError> assertFailureIs(result: BackupResult<*>) {
        assertTrue("Expected the requested error type, got ${failure(result)}", failure(result) is T)
    }

    @Serializable
    private data class TestSnapshot(
        val title: String,
        val entries: List<String>,
    )
}
