package com.muslimplanner.domain.entitlement

import kotlinx.coroutines.flow.StateFlow

/**
 * UI-facing boundary for feature access. A Google Play Billing implementation
 * can replace the MVP implementation without making presentation code depend on
 * purchase tokens, Play account APIs, or a server session.
 */
interface EntitlementRepository {
    val entitlementState: StateFlow<EntitlementState>

    fun featureAccess(feature: PremiumFeature): FeatureAccess

    /** Re-checks entitlement when a production billing implementation is available. */
    suspend fun refreshEntitlement(): EntitlementState

    /** Requests a user-initiated restoration of purchases through the active billing adapter. */
    suspend fun restorePurchases(): RestorePurchasesOutcome
}

/** Explicit restore result so the MVP cannot masquerade as a successful purchase. */
sealed interface RestorePurchasesOutcome {
    val finalState: EntitlementState

    data class Restored(override val finalState: EntitlementState) : RestorePurchasesOutcome

    data object NoPurchasesFound : RestorePurchasesOutcome {
        override val finalState: EntitlementState = EntitlementState.Free
    }

    data object BillingNotConfigured : RestorePurchasesOutcome {
        override val finalState: EntitlementState = EntitlementState.Free
    }

    data object Offline : RestorePurchasesOutcome {
        override val finalState: EntitlementState = EntitlementState.Offline
    }

    data class VerificationFailed(
        override val finalState: EntitlementState.VerificationError,
    ) : RestorePurchasesOutcome
}
