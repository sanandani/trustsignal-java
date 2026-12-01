package io.github.sanandani.trustsignal.model;

import java.time.Instant;
import java.util.Objects;

/**
 * A synthetic or user-supplied assertion with a stable identifier and validity window.
 *
 * @param id stable claim identifier
 * @param subject subject described by the claim
 * @param statement assertion supplied by the caller
 * @param issuedAt start of the validity window
 * @param expiresAt end of the validity window, not before {@code issuedAt}
 */
public record Claim(String id, String subject, String statement, Instant issuedAt, Instant expiresAt) {
    /**
     * Creates a claim.
     *
     * @throws NullPointerException if any component is null
     * @throws IllegalArgumentException if expiry precedes issue time
     */
    public Claim {
        Objects.requireNonNull(id); Objects.requireNonNull(subject); Objects.requireNonNull(statement);
        Objects.requireNonNull(issuedAt); Objects.requireNonNull(expiresAt);
        if (expiresAt.isBefore(issuedAt)) throw new IllegalArgumentException("expiry precedes issue time");
    }
}
