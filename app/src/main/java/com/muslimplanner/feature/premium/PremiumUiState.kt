package com.muslimplanner.feature.premium

import com.muslimplanner.domain.entitlement.EntitlementState
import com.muslimplanner.domain.entitlement.PremiumFeature
import com.muslimplanner.domain.entitlement.PremiumFeatureCatalog

/** Presentation-only model; no payment mechanism or customer data is stored here. */
data class PremiumUiState(
    val entitlementState: EntitlementState,
    val freeFeatures: List<PremiumFeature> = PremiumFeatureCatalog.freeFeatures,
    val premiumFeatures: List<PremiumFeature> = PremiumFeatureCatalog.premiumFeatures,
    /** False in the MVP so the UI never presents an inert or fake purchase flow. */
    val restorePurchasesEnabled: Boolean = false,
)

object PremiumUiStateMapper {
    fun from(entitlementState: EntitlementState): PremiumUiState = PremiumUiState(
        entitlementState = entitlementState,
    )
}
