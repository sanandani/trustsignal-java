package io.github.sanandani.trustsignal.verify;

/** Caller-supplied capability for checking claim revocation. */
@FunctionalInterface
public interface RevocationChecker {
    /**
     * Checks whether a claim is revoked under an issuer key.
     *
     * @param keyId the issuer key identifier
     * @param claimId the stable claim identifier
     * @return {@code true} when the claim is revoked
     */
    boolean isRevoked(String keyId, String claimId);
}
