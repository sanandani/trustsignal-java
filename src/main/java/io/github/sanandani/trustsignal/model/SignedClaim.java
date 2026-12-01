package io.github.sanandani.trustsignal.model;

import java.util.Objects;

/**
 * Signed claim. Signature bytes are defensively copied at both boundaries.
 *
 * @param claim the asserted content and validity window
 * @param signature signature bytes, interpreted by the configured verifier
 * @param keyId identifier used to select issuer policy and key material
 */
public record SignedClaim(Claim claim, byte[] signature, String keyId) {
    /**
     * Creates a signed claim and copies the signature bytes.
     *
     * @throws NullPointerException if any component is null
     */
    public SignedClaim {
        Objects.requireNonNull(claim); Objects.requireNonNull(signature); Objects.requireNonNull(keyId);
        signature = signature.clone();
    }
    /** @return a defensive copy of the signature bytes */
    @Override public byte[] signature() { return signature.clone(); }
}
