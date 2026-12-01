package com.muslimplanner.data.repository

import com.muslimplanner.domain.model.FinanceTransaction
import com.muslimplanner.domain.model.FinanceTransactionType
import com.muslimplanner.domain.model.Habit
import com.muslimplanner.domain.model.HabitType
import com.muslimplanner.domain.model.PrayerLog
import com.muslimplanner.domain.model.PrayerLogStatus
import com.muslimplanner.domain.model.PrayerType
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RepositoryValidationTest {
    @Test
    fun currencyIsNormalizedToCanonicalIsoCode() {
        assertEquals("KGS", RepositoryValidation.normalizedCurrency(" kgs "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun currencyRejectsMalformedIsoCodes() {
        RepositoryValidation.normalizedCurrency("som")
    }

    @Test
    fun quantitativeHabitAcceptsPositiveTargetAndSevenDaySchedule() {
        RepositoryValidation.habit(
            Habit(
                title = "Read",
                type = HabitType.QUANTITY,
                targetValue = 20.0,
                scheduleDaysMask = Habit.ALL_DAYS_MASK,
            ),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun completedPrayerLogRequiresCompletionTime() {
        RepositoryValidation.prayerLog(
            PrayerLog(
                date = LocalDate.of(2026, 10, 12),
                prayerType = PrayerType.FAJR,
                status = PrayerLogStatus.COMPLETED,
                completedAt = null,
            ),
        )
    }

    @Test
    fun positiveTransactionInLocalCurrencyIsValid() {
        RepositoryValidation.financeTransaction(
            FinanceTransaction(
                type = FinanceTransactionType.EXPENSE,
                amountMinorUnits = 12_500,
                currencyCode = "KGS",
                occurredAt = Instant.parse("2026-10-12T06:00:00Z"),
            ),
        )
    }
}
