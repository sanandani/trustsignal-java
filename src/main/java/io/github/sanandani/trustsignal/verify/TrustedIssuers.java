package io.github.sanandani.trustsignal.verify;

/** Caller-supplied policy that decides which issuer key identifiers are trusted. */
@FunctionalInterface
public interface TrustedIssuers {
    /**
     * Checks whether an issuer key is trusted for the current application.
     *
     * @param keyId the issuer key identifier
     * @return {@code true} when the application trusts the issuer
     */
    boolean trusts(String keyId);
}
