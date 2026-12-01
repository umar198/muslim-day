package com.muslimplanner.core.prayer

import com.muslimplanner.domain.model.PrayerSettings
import com.muslimplanner.domain.model.PrayerType
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/**
 * User-selectable calculation methods supported by the bundled Adhan 1.2.1
 * library. [OTHER] is intentionally not exposed: the persisted settings model
 * does not contain the custom angles it would need, so treating it as a real
 * method would produce a misleading schedule.
 */
enum class PrayerCalculationMethod {
    MUSLIM_WORLD_LEAGUE,
    EGYPTIAN,
    KARACHI,
    UMM_AL_QURA,
    DUBAI,
    MOON_SIGHTING_COMMITTEE,
    NORTH_AMERICA,
    KUWAIT,
    QATAR,
    SINGAPORE,
    ;

    val storageId: String
        get() = name

    companion object {
        fun fromStorageId(value: String): PrayerCalculationMethod? {
            val normalized = value.trim().uppercase(Locale.ROOT)
            return entries.firstOrNull { it.storageId == normalized }
        }
    }
}

/** The two Asr shadow-length rules supplied by Adhan. */
enum class PrayerAsrRule {
    SHAFI,
    HANAFI,
    ;

    val storageId: String
        get() = name

    companion object {
        fun fromStorageId(value: String): PrayerAsrRule? {
            val normalized = value.trim().uppercase(Locale.ROOT)
            return entries.firstOrNull { it.storageId == normalized }
        }
    }
}

/** Bounds used by Adhan when astronomical twilight is unavailable at high latitude. */
enum class PrayerHighLatitudeRule {
    MIDDLE_OF_THE_NIGHT,
    SEVENTH_OF_THE_NIGHT,
    TWILIGHT_ANGLE,
    ;

    val storageId: String
        get() = name

    companion object {
        fun fromStorageId(value: String): PrayerHighLatitudeRule? {
            val normalized = value.trim().uppercase(Locale.ROOT)
            return entries.firstOrNull { it.storageId == normalized }
        }
    }
}

/**
 * Optional manual corrections in minutes. They are passed to Adhan's official
 * adjustment mechanism; no replacement calculation formula is introduced here.
 */
data class PrayerTimeAdjustments(
    val fajrMinutes: Int = 0,
    val dhuhrMinutes: Int = 0,
    val asrMinutes: Int = 0,
    val maghribMinutes: Int = 0,
    val ishaMinutes: Int = 0,
) {
    internal fun asPairs(): List<Pair<PrayerType, Int>> = listOf(
        PrayerType.FAJR to fajrMinutes,
        PrayerType.DHUHR to dhuhrMinutes,
        PrayerType.ASR to asrMinutes,
        PrayerType.MAGHRIB to maghribMinutes,
        PrayerType.ISHA to ishaMinutes,
    )

    companion object {
        /**
         * A six-hour bound rejects damaged imports without preventing ordinary
         * local corrections. It is deliberately much wider than a normal
         * one-to-few-minute local timetable correction.
         */
        const val MAX_ABSOLUTE_MINUTES: Int = 360
    }
}

/**
 * Complete, calculation-only settings. These do not represent an account,
 * network request, or a database record.
 */
data class PrayerCalculationSettings(
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val calculationMethod: PrayerCalculationMethod,
    val asrRule: PrayerAsrRule,
    val highLatitudeRule: PrayerHighLatitudeRule = PrayerHighLatitudeRule.MIDDLE_OF_THE_NIGHT,
    val manualAdjustments: PrayerTimeAdjustments = PrayerTimeAdjustments(),
)

/** A calculated time is always represented as an absolute instant. */
data class CalculatedPrayerTime(
    val prayerType: PrayerType,
    val scheduledAt: Instant,
) {
    fun inZone(zoneId: ZoneId): ZonedDateTime = scheduledAt.atZone(zoneId)
}

/**
 * The canonical, ordered five-prayer schedule for one requested local date.
 * [timeZone] is retained for display and notification integration; callers
 * should never format [CalculatedPrayerTime.scheduledAt] in a device-default
 * time zone.
 */
data class PrayerSchedule(
    val date: LocalDate,
    val timeZone: ZoneId,
    val calculationMethod: PrayerCalculationMethod,
    val asrRule: PrayerAsrRule,
    val prayerTimes: List<CalculatedPrayerTime>,
) {
    init {
        require(prayerTimes.map(CalculatedPrayerTime::prayerType) == PrayerType.entries.toList()) {
            "A prayer schedule must contain each of the five prayers in canonical order."
        }
    }

    fun timeFor(prayerType: PrayerType): Instant =
        prayerTimes.first { it.prayerType == prayerType }.scheduledAt
}

sealed interface PrayerCalculationOutcome {
    data class Success(val schedule: PrayerSchedule) : PrayerCalculationOutcome
    data class Failure(val error: PrayerCalculationError) : PrayerCalculationOutcome
}

/**
 * Typed failures allow UI to explain a settings problem without substituting
 * guessed prayer times.
 */
sealed interface PrayerCalculationError {
    data object CoordinatesMissing : PrayerCalculationError
    data class InvalidLatitude(val value: Double) : PrayerCalculationError
    data class InvalidLongitude(val value: Double) : PrayerCalculationError
    data class InvalidTimeZone(val timeZoneId: String) : PrayerCalculationError
    data class UnsupportedCalculationMethod(val storedValue: String) : PrayerCalculationError
    data class UnsupportedAsrRule(val storedValue: String) : PrayerCalculationError
    data class UnsupportedHighLatitudeRule(val storedValue: String) : PrayerCalculationError
    data class InvalidManualAdjustment(
        val prayerType: PrayerType,
        val minutes: Int,
    ) : PrayerCalculationError

    data class InvalidManualAdjustmentsPayload(val detail: String) : PrayerCalculationError
    data class LibraryCalculationFailed(val detail: String) : PrayerCalculationError
}

sealed interface PrayerSettingsMappingOutcome {
    data class Success(val settings: PrayerCalculationSettings) : PrayerSettingsMappingOutcome
    data class Failure(val error: PrayerCalculationError) : PrayerSettingsMappingOutcome
}

sealed interface PrayerManualAdjustmentsDecodeOutcome {
    data class Success(val adjustments: PrayerTimeAdjustments) : PrayerManualAdjustmentsDecodeOutcome
    data class Failure(val error: PrayerCalculationError.InvalidManualAdjustmentsPayload) :
        PrayerManualAdjustmentsDecodeOutcome
}

/**
 * Versioned ownership of [PrayerSettings.manualAdjustmentsJson]. Keeping this
 * codec here means Room only persists the payload and does not decide how a
 * timetable correction should be interpreted.
 */
object PrayerManualAdjustmentsCodec {
    const val SCHEMA_VERSION: Int = 1

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = false
    }

    fun encode(adjustments: PrayerTimeAdjustments): String =
        json.encodeToString(
            StoredPrayerTimeAdjustments(
                schemaVersion = SCHEMA_VERSION,
                fajrMinutes = adjustments.fajrMinutes,
                dhuhrMinutes = adjustments.dhuhrMinutes,
                asrMinutes = adjustments.asrMinutes,
                maghribMinutes = adjustments.maghribMinutes,
                ishaMinutes = adjustments.ishaMinutes,
            ),
        )

    fun decode(rawValue: String?): PrayerManualAdjustmentsDecodeOutcome {
        if (rawValue.isNullOrBlank()) {
            return PrayerManualAdjustmentsDecodeOutcome.Success(PrayerTimeAdjustments())
        }

        val decoded = try {
            json.decodeFromString<StoredPrayerTimeAdjustments>(rawValue)
        } catch (exception: Exception) {
            return PrayerManualAdjustmentsDecodeOutcome.Failure(
                PrayerCalculationError.InvalidManualAdjustmentsPayload(
                    exception.message ?: "The manual adjustments payload is not valid JSON.",
                ),
            )
        }

        if (decoded.schemaVersion != SCHEMA_VERSION) {
            return PrayerManualAdjustmentsDecodeOutcome.Failure(
                PrayerCalculationError.InvalidManualAdjustmentsPayload(
                    "Unsupported manual adjustments schema version: ${decoded.schemaVersion}.",
                ),
            )
        }

        return PrayerManualAdjustmentsDecodeOutcome.Success(
            PrayerTimeAdjustments(
                fajrMinutes = decoded.fajrMinutes,
                dhuhrMinutes = decoded.dhuhrMinutes,
                asrMinutes = decoded.asrMinutes,
                maghribMinutes = decoded.maghribMinutes,
                ishaMinutes = decoded.ishaMinutes,
            ),
        )
    }

    @Serializable
    private data class StoredPrayerTimeAdjustments(
        val schemaVersion: Int,
        val fajrMinutes: Int = 0,
        val dhuhrMinutes: Int = 0,
        val asrMinutes: Int = 0,
        val maghribMinutes: Int = 0,
        val ishaMinutes: Int = 0,
    )
}

/**
 * Bridge from the existing locally persisted [PrayerSettings] model. The
 * strings intentionally use the stable enum IDs above, for example
 * `MUSLIM_WORLD_LEAGUE`, `HANAFI`, and `MIDDLE_OF_THE_NIGHT`.
 */
object PrayerSettingsMapper {
    fun fromDomain(value: PrayerSettings): PrayerSettingsMappingOutcome {
        val latitude = value.latitude ?: return PrayerSettingsMappingOutcome.Failure(
            PrayerCalculationError.CoordinatesMissing,
        )
        val longitude = value.longitude ?: return PrayerSettingsMappingOutcome.Failure(
            PrayerCalculationError.CoordinatesMissing,
        )
        val method = PrayerCalculationMethod.fromStorageId(value.calculationMethod)
            ?: return PrayerSettingsMappingOutcome.Failure(
                PrayerCalculationError.UnsupportedCalculationMethod(value.calculationMethod),
            )
        val asrRule = PrayerAsrRule.fromStorageId(value.asrRule)
            ?: return PrayerSettingsMappingOutcome.Failure(
                PrayerCalculationError.UnsupportedAsrRule(value.asrRule),
            )
        val highLatitudeRule = when (val rawValue = value.highLatitudeRule) {
            null, "" -> PrayerHighLatitudeRule.MIDDLE_OF_THE_NIGHT
            else -> PrayerHighLatitudeRule.fromStorageId(rawValue)
                ?: return PrayerSettingsMappingOutcome.Failure(
                    PrayerCalculationError.UnsupportedHighLatitudeRule(rawValue),
                )
        }
        val adjustments = when (val decoded = PrayerManualAdjustmentsCodec.decode(value.manualAdjustmentsJson)) {
            is PrayerManualAdjustmentsDecodeOutcome.Success -> decoded.adjustments
            is PrayerManualAdjustmentsDecodeOutcome.Failure -> {
                return PrayerSettingsMappingOutcome.Failure(decoded.error)
            }
        }
        val mapped = PrayerCalculationSettings(
            latitude = latitude,
            longitude = longitude,
            timeZoneId = value.timeZoneId,
            calculationMethod = method,
            asrRule = asrRule,
            highLatitudeRule = highLatitudeRule,
            manualAdjustments = adjustments,
        )

        return PrayerCalculationSettingsValidator.validate(mapped)?.let {
            PrayerSettingsMappingOutcome.Failure(it)
        } ?: PrayerSettingsMappingOutcome.Success(mapped)
    }
}

internal object PrayerCalculationSettingsValidator {
    fun validate(settings: PrayerCalculationSettings): PrayerCalculationError? {
        if (!settings.latitude.isFinite() || settings.latitude !in -90.0..90.0) {
            return PrayerCalculationError.InvalidLatitude(settings.latitude)
        }
        if (!settings.longitude.isFinite() || settings.longitude !in -180.0..180.0) {
            return PrayerCalculationError.InvalidLongitude(settings.longitude)
        }
        try {
            ZoneId.of(settings.timeZoneId)
        } catch (_: DateTimeException) {
            return PrayerCalculationError.InvalidTimeZone(settings.timeZoneId)
        }
        settings.manualAdjustments.asPairs().firstOrNull { (_, minutes) ->
            minutes !in -PrayerTimeAdjustments.MAX_ABSOLUTE_MINUTES..
                PrayerTimeAdjustments.MAX_ABSOLUTE_MINUTES
        }?.let { (prayerType, minutes) ->
            return PrayerCalculationError.InvalidManualAdjustment(prayerType, minutes)
        }
        return null
    }
}
