package com.muslimplanner.core.entitlement

import com.muslimplanner.domain.entitlement.EntitlementAccessPolicy
import com.muslimplanner.domain.entitlement.EntitlementRepository
import com.muslimplanner.domain.entitlement.EntitlementState
import com.muslimplanner.domain.entitlement.FeatureAccess
import com.muslimplanner.domain.entitlement.PremiumFeature
import com.muslimplanner.domain.entitlement.RestorePurchasesOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Release-safe MVP implementation while Google Play Billing is intentionally
 * deferred. It has no purchase mutation API, does not read a persisted Boolean,
 * and can therefore never grant or simulate Premium access.
 *
 * A real billing adapter should replace this class only after product setup and
 * trusted purchase verification are complete. Existing local user records stay
 * in Room regardless of the entitlement state.
 */
class MvpEntitlementRepository : EntitlementRepository {
    private val mutableEntitlementState = MutableStateFlow<EntitlementState>(EntitlementState.Free)

    override val entitlementState: StateFlow<EntitlementState> = mutableEntitlementState.asStateFlow()

    override fun featureAccess(feature: PremiumFeature): FeatureAccess =
        EntitlementAccessPolicy.availabilityFor(feature, mutableEntitlementState.value)

    override suspend fun refreshEntitlement(): EntitlementState {
        // No billing SDK or remote verifier is configured in this release.
        mutableEntitlementState.value = EntitlementState.Free
        return EntitlementState.Free
    }

    override suspend fun restorePurchases(): RestorePurchasesOutcome {
        // The transient state lets UI code model the future restore flow without
        // claiming that a Play purchase was checked or restored in the MVP.
        mutableEntitlementState.value = EntitlementState.Restoring
        mutableEntitlementState.value = EntitlementState.Free
        return RestorePurchasesOutcome.BillingNotConfigured
    }
}
