package com.muslimplanner.core.backup

/**
 * Stable identifiers for the portable local-backup format.
 *
 * Keep these separate from Room's database version. A Room migration can change
 * independently of the portable file schema, while a future backup adapter can
 * explicitly support more than one [BackupPayload.schemaVersion].
 */
object BackupFormat {
    const val FORMAT_ID = "com.muslimplanner.backup"
    const val CHECKSUM_ALGORITHM = "SHA-256"

    const val CURRENT_ENVELOPE_VERSION = 1
    const val CURRENT_PAYLOAD_VERSION = 1
    const val CURRENT_SCHEMA_VERSION = 1
}
