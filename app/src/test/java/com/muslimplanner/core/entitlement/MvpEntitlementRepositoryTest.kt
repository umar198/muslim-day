package com.muslimplanner.core.entitlement

import com.muslimplanner.domain.entitlement.EntitlementState
import com.muslimplanner.domain.entitlement.FeatureAccessStatus
import com.muslimplanner.domain.entitlement.PremiumFeatureCatalog
import com.muslimplanner.domain.entitlement.RestorePurchasesOutcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class MvpEntitlementRepositoryTest {
    @Test
    fun `release MVP stays free and never fabricates a restored entitlement`() = runTest {
        val repository = MvpEntitlementRepository()

        assertEquals(EntitlementState.Free, repository.entitlementState.value)
        assertEquals(
            FeatureAccessStatus.AVAILABLE_FREE,
            repository.featureAccess(PremiumFeatureCatalog.prayerSchedule).status,
        )
        assertEquals(
            FeatureAccessStatus.REQUIRES_PREMIUM,
            repository.featureAccess(PremiumFeatureCatalog.longRangeAnalytics).status,
        )

        assertEquals(EntitlementState.Free, repository.refreshEntitlement())
        assertEquals(RestorePurchasesOutcome.BillingNotConfigured, repository.restorePurchases())
        assertEquals(EntitlementState.Free, repository.entitlementState.value)
        assertEquals(
            FeatureAccessStatus.REQUIRES_PREMIUM,
            repository.featureAccess(PremiumFeatureCatalog.longRangeAnalytics).status,
        )
    }
}
