package io.github.sanandani.trustsignal.verify;

import io.github.sanandani.trustsignal.model.*;
import java.time.Clock;

/** Evaluates one signed claim with caller-provided trust capabilities. */
@FunctionalInterface
public interface SignalVerifier {
    /**
     * Evaluates a signed claim.
     *
     * @param claim the claim to evaluate
     * @return a verified, inferred, unverifiable, or invalid outcome
     */
    SignalOutcome verify(SignedClaim claim);

    /**
     * Composes issuer, expiry, revocation, and signature checks in that order.
     * The caller controls time and every trust decision through injected capabilities.
     *
     * @param clock the clock used for expiry checks
     * @param signatures the signature-verification capability
     * @param issuers the trusted-issuer policy
     * @param revocations the revocation-checking capability
     * @return a verifier using the supplied capabilities
     */
    static SignalVerifier composed(Clock clock, SignatureVerifier signatures, TrustedIssuers issuers, RevocationChecker revocations) {
        return signed -> {
            if (!issuers.trusts(signed.keyId())) return new SignalOutcome.Unverifiable(SignalOutcome.Reason.UNKNOWN_ISSUER);
            if (clock.instant().isAfter(signed.claim().expiresAt())) return new SignalOutcome.Unverifiable(SignalOutcome.Reason.EXPIRED);
            if (revocations.isRevoked(signed.keyId(), signed.claim().id())) return new SignalOutcome.Invalid(SignalOutcome.InvalidReason.REVOKED);
            return signatures.verify(signed) ? new SignalOutcome.Verified() : new SignalOutcome.Invalid(SignalOutcome.InvalidReason.BAD_SIGNATURE);
        };
    }
}
