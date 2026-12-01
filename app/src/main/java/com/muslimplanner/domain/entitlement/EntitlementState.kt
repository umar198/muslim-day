package com.muslimplanner.domain.entitlement

import java.time.Instant

/**
 * Result of a trusted Google Play verification in a future billing adapter.
 * These values are product states, not a user account or a locally persisted
 * `premium=true` flag.
 */
sealed interface EntitlementState {
    /** No verified Premium entitlement. Free features remain fully usable. */
    data object Free : EntitlementState

    /** A currently verified entitlement; [validUntil] is null for a non-expiring product. */
    data class Active(val validUntil: Instant? = null) : EntitlementState

    /** The subscription was cancelled but the verified paid period is still open. */
    data class CancelledUntil(val accessUntil: Instant) : EntitlementState

    /** A formerly verified entitlement has expired. Stored user data is never removed. */
    data class Expired(val expiredAt: Instant? = null) : EntitlementState

    /** A restore request is currently being checked by the billing implementation. */
    data object Restoring : EntitlementState

    /** Billing cannot be verified because a required network connection is unavailable. */
    data object Offline : EntitlementState

    /** Billing returned data that could not be safely verified. */
    data class VerificationError(
        val reason: EntitlementVerificationFailure,
        val diagnosticCode: String? = null,
    ) : EntitlementState
}

/** Stable, presentation-safe categories for entitlement verification failures. */
enum class EntitlementVerificationFailure {
    BILLING_UNAVAILABLE,
    PURCHASE_NOT_RECOGNIZED,
    PURCHASE_EXPIRED,
    UNEXPECTED_RESPONSE,
}
