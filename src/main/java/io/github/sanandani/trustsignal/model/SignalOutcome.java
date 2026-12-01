package io.github.sanandani.trustsignal.model;

import java.util.Objects;

/**
 * The result of evaluating one signal without collapsing unknown evidence into invalid evidence.
 */
public sealed interface SignalOutcome permits SignalOutcome.Verified, SignalOutcome.Inferred,
        SignalOutcome.Unverifiable, SignalOutcome.Invalid {
    /** Evidence that passed every configured verification capability. */
    record Verified() implements SignalOutcome { }

    /**
     * Evidence inferred from a stated basis rather than cryptographically verified.
     *
     * @param basis the non-null explanation for the inference
     * @param confidence a finite confidence from {@code 0.0} through {@code 1.0}
     */
    record Inferred(String basis, double confidence) implements SignalOutcome {
        public Inferred { Objects.requireNonNull(basis); unit(confidence); }
    }

    /**
     * Evidence that could not be verified with the available information or time.
     *
     * @param reason why verification could not produce a result
     */
    record Unverifiable(Reason reason) implements SignalOutcome {
        public Unverifiable { Objects.requireNonNull(reason); }
    }

    /**
     * Evidence that failed a configured trust check and must not affect a score.
     *
     * @param reason the failed trust check
     */
    record Invalid(InvalidReason reason) implements SignalOutcome {
        public Invalid { Objects.requireNonNull(reason); }
    }

    /** Reasons that leave evidence unknown rather than invalid. */
    enum Reason { MISSING, EXPIRED, UNKNOWN_ISSUER, TIMEOUT }

    /** Reasons that make evidence invalid. */
    enum InvalidReason { BAD_SIGNATURE, REVOKED }
    private static void unit(double value) {
        if (!Double.isFinite(value) || value < 0 || value > 1) throw new IllegalArgumentException("expected value in [0,1]");
    }
}
