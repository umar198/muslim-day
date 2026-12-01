package com.muslimplanner.core.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.muslimplanner.domain.model.PrayerSettings
import com.muslimplanner.domain.model.PrayerType
import java.time.LocalDate
import java.time.ZoneId

/**
 * Offline prayer calculation boundary. Its only calculation dependency is the
 * bundled Adhan library; it never queries a web API or derives substitute times
 * itself.
 */
interface PrayerScheduleCalculator {
    fun calculate(
        date: LocalDate,
        settings: PrayerCalculationSettings,
    ): PrayerCalculationOutcome
}

class AdhanPrayerScheduleCalculator : PrayerScheduleCalculator {
    /**
     * Convenience bridge for the current Room/domain model. It makes malformed
     * stored settings a typed [PrayerCalculationOutcome.Failure] instead of a
     * runtime crash or fabricated schedule.
     */
    fun calculate(
        date: LocalDate,
        settings: PrayerSettings,
    ): PrayerCalculationOutcome = when (val mapping = PrayerSettingsMapper.fromDomain(settings)) {
        is PrayerSettingsMappingOutcome.Success -> calculate(date, mapping.settings)
        is PrayerSettingsMappingOutcome.Failure -> PrayerCalculationOutcome.Failure(mapping.error)
    }

    override fun calculate(
        date: LocalDate,
        settings: PrayerCalculationSettings,
    ): PrayerCalculationOutcome {
        PrayerCalculationSettingsValidator.validate(settings)?.let { error ->
            return PrayerCalculationOutcome.Failure(error)
        }

        // The settings validator above has already established that this is a
        // valid IANA ID. Retaining it in the schedule prevents device-default
        // timezone formatting from changing a selected city's timetable.
        val zoneId = ZoneId.of(settings.timeZoneId)
        val adhanTimes = try {
            PrayerTimes(
                Coordinates(settings.latitude, settings.longitude),
                DateComponents(date.year, date.monthValue, date.dayOfMonth),
                settings.toAdhanParameters(),
            )
        } catch (exception: Exception) {
            return PrayerCalculationOutcome.Failure(
                PrayerCalculationError.LibraryCalculationFailed(
                    exception.message ?: "Adhan could not calculate this date and location.",
                ),
            )
        }

        val rawTimes = listOf(
            PrayerType.FAJR to adhanTimes.fajr,
            PrayerType.DHUHR to adhanTimes.dhuhr,
            PrayerType.ASR to adhanTimes.asr,
            PrayerType.MAGHRIB to adhanTimes.maghrib,
            PrayerType.ISHA to adhanTimes.isha,
        )
        val unavailablePrayer = rawTimes.firstOrNull { (_, time) -> time == null }
        if (unavailablePrayer != null) {
            return PrayerCalculationOutcome.Failure(
                PrayerCalculationError.LibraryCalculationFailed(
                    "Adhan did not return a time for ${unavailablePrayer.first.name} on $date.",
                ),
            )
        }

        val calculatedTimes = rawTimes.map { (prayerType, time) ->
            CalculatedPrayerTime(
                prayerType = prayerType,
                scheduledAt = checkNotNull(time).toInstant(),
            )
        }

        return try {
            PrayerCalculationOutcome.Success(
                PrayerSchedule(
                    date = date,
                    timeZone = zoneId,
                    calculationMethod = settings.calculationMethod,
                    asrRule = settings.asrRule,
                    prayerTimes = calculatedTimes,
                ),
            )
        } catch (exception: IllegalArgumentException) {
            PrayerCalculationOutcome.Failure(
                PrayerCalculationError.LibraryCalculationFailed(
                    exception.message ?: "Adhan returned an incomplete schedule.",
                ),
            )
        }
    }
}

private fun PrayerCalculationSettings.toAdhanParameters(): CalculationParameters {
    val parameters = calculationMethod.toAdhanCalculationMethod().getParameters()
    parameters.madhab = asrRule.toAdhanMadhab()
    parameters.highLatitudeRule = highLatitudeRule.toAdhanHighLatitudeRule()
    parameters.adjustments = PrayerAdjustments(
        manualAdjustments.fajrMinutes,
        0, // Sunrise is not part of the five-prayer user model.
        manualAdjustments.dhuhrMinutes,
        manualAdjustments.asrMinutes,
        manualAdjustments.maghribMinutes,
        manualAdjustments.ishaMinutes,
    )
    return parameters
}

private fun PrayerCalculationMethod.toAdhanCalculationMethod(): CalculationMethod = when (this) {
    PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE
    PrayerCalculationMethod.EGYPTIAN -> CalculationMethod.EGYPTIAN
    PrayerCalculationMethod.KARACHI -> CalculationMethod.KARACHI
    PrayerCalculationMethod.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA
    PrayerCalculationMethod.DUBAI -> CalculationMethod.DUBAI
    PrayerCalculationMethod.MOON_SIGHTING_COMMITTEE -> CalculationMethod.MOON_SIGHTING_COMMITTEE
    PrayerCalculationMethod.NORTH_AMERICA -> CalculationMethod.NORTH_AMERICA
    PrayerCalculationMethod.KUWAIT -> CalculationMethod.KUWAIT
    PrayerCalculationMethod.QATAR -> CalculationMethod.QATAR
    PrayerCalculationMethod.SINGAPORE -> CalculationMethod.SINGAPORE
}

private fun PrayerAsrRule.toAdhanMadhab(): Madhab = when (this) {
    PrayerAsrRule.SHAFI -> Madhab.SHAFI
    PrayerAsrRule.HANAFI -> Madhab.HANAFI
}

private fun PrayerHighLatitudeRule.toAdhanHighLatitudeRule(): HighLatitudeRule = when (this) {
    PrayerHighLatitudeRule.MIDDLE_OF_THE_NIGHT -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
    PrayerHighLatitudeRule.SEVENTH_OF_THE_NIGHT -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
    PrayerHighLatitudeRule.TWILIGHT_ANGLE -> HighLatitudeRule.TWILIGHT_ANGLE
}
