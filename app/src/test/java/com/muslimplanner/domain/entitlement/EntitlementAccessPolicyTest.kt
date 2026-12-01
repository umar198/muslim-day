package com.muslimplanner.domain.entitlement

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntitlementAccessPolicyTest {
    private val now = Instant.parse("2026-10-12T08:00:00Z")

    @Test
    fun `free basics remain available in every entitlement state`() {
        val freeFeature = PremiumFeatureCatalog.prayerSchedule
        statesUnderTest().forEach { state ->
            val access = EntitlementAccessPolicy.availabilityFor(freeFeature, state, now)

            assertEquals("$state must not lock a free feature", FeatureAccessStatus.AVAILABLE_FREE, access.status)
            assertTrue(access.isAvailable)
        }
    }

    @Test
    fun `premium feature access matrix respects active and cancelled paid periods`() {
        val premiumFeature = PremiumFeatureCatalog.longRangeAnalytics
        val cases = listOf(
            EntitlementState.Free to FeatureAccessStatus.REQUIRES_PREMIUM,
            EntitlementState.Active(now.plusSeconds(60)) to FeatureAccessStatus.AVAILABLE_WITH_PREMIUM,
            EntitlementState.CancelledUntil(now.plusSeconds(60)) to FeatureAccessStatus.AVAILABLE_WITH_PREMIUM,
            EntitlementState.Expired(now.minusSeconds(1)) to FeatureAccessStatus.REQUIRES_PREMIUM,
            EntitlementState.Restoring to FeatureAccessStatus.RESTORING_PURCHASES,
            EntitlementState.Offline to FeatureAccessStatus.OFFLINE_UNVERIFIED,
            EntitlementState.VerificationError(EntitlementVerificationFailure.UNEXPECTED_RESPONSE) to
                FeatureAccessStatus.VERIFICATION_FAILED,
        )

        cases.forEach { (state, expected) ->
            val access = EntitlementAccessPolicy.availabilityFor(premiumFeature, state, now)
            assertEquals("Unexpected access for $state", expected, access.status)
        }
    }

    @Test
    fun `expired timestamps do not retain premium access even if a stale state remains in memory`() {
        val premiumFeature = PremiumFeatureCatalog.expenseForecasting
        val activeButExpired = EntitlementState.Active(now.minusSeconds(1))
        val cancelledButExpired = EntitlementState.CancelledUntil(now.minusSeconds(1))

        listOf(activeButExpired, cancelledButExpired).forEach { state ->
            val access = EntitlementAccessPolicy.availabilityFor(premiumFeature, state, now)
            assertEquals(FeatureAccessStatus.REQUIRES_PREMIUM, access.status)
            assertFalse(access.isAvailable)
        }
    }

    private fun statesUnderTest(): List<EntitlementState> = listOf(
        EntitlementState.Free,
        EntitlementState.Active(now.plusSeconds(60)),
        EntitlementState.CancelledUntil(now.plusSeconds(60)),
        EntitlementState.Expired(now.minusSeconds(60)),
        EntitlementState.Restoring,
        EntitlementState.Offline,
        EntitlementState.VerificationError(EntitlementVerificationFailure.PURCHASE_NOT_RECOGNIZED),
    )
}
