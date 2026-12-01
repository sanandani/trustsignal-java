package io.github.sanandani.trustsignal.verify;
import io.github.sanandani.trustsignal.model.SignedClaim;

/** Caller-supplied capability for checking a signed claim against trusted key material. */
@FunctionalInterface
public interface SignatureVerifier {
    /**
     * Checks a claim signature.
     *
     * @param claim the signed claim to check
     * @return {@code true} only when the signature is valid for the claim
     */
    boolean verify(SignedClaim claim);
}
