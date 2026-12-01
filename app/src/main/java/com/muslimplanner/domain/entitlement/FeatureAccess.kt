package com.muslimplanner.domain.entitlement

import java.time.Instant

/** Dynamic availability shown to the UI after a feature and entitlement state are evaluated. */
enum class FeatureAccessStatus {
    AVAILABLE_FREE,
    AVAILABLE_WITH_PREMIUM,
    REQUIRES_PREMIUM,
    RESTORING_PURCHASES,
    OFFLINE_UNVERIFIED,
    VERIFICATION_FAILED,
}

data class FeatureAccess(
    val feature: PremiumFeature,
    val status: FeatureAccessStatus,
) {
    val isAvailable: Boolean
        get() = status == FeatureAccessStatus.AVAILABLE_FREE ||
            status == FeatureAccessStatus.AVAILABLE_WITH_PREMIUM
}

/**
 * One policy for every screen. The early free return is deliberate: a billing
 * outage, expired subscription or verification error can never lock prayer,
 * planning, backup, or any other free capability.
 */
object EntitlementAccessPolicy {
    fun availabilityFor(
        feature: PremiumFeature,
        entitlement: EntitlementState,
        now: Instant = Instant.now(),
    ): FeatureAccess {
        if (!feature.isPremium) {
            return FeatureAccess(feature, FeatureAccessStatus.AVAILABLE_FREE)
        }

        val status = when (entitlement) {
            is EntitlementState.Active -> {
                if (entitlement.validUntil == null || entitlement.validUntil.isAfter(now)) {
                    FeatureAccessStatus.AVAILABLE_WITH_PREMIUM
                } else {
                    FeatureAccessStatus.REQUIRES_PREMIUM
                }
            }

            is EntitlementState.CancelledUntil -> {
                if (entitlement.accessUntil.isAfter(now)) {
                    FeatureAccessStatus.AVAILABLE_WITH_PREMIUM
                } else {
                    FeatureAccessStatus.REQUIRES_PREMIUM
                }
            }

            EntitlementState.Free,
            is EntitlementState.Expired
            -> FeatureAccessStatus.REQUIRES_PREMIUM

            EntitlementState.Restoring -> FeatureAccessStatus.RESTORING_PURCHASES
            EntitlementState.Offline -> FeatureAccessStatus.OFFLINE_UNVERIFIED
            is EntitlementState.VerificationError -> FeatureAccessStatus.VERIFICATION_FAILED
        }
        return FeatureAccess(feature, status)
    }
}
