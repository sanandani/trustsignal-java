package io.github.sanandani.trustsignal.model;

import java.util.List;
import java.util.Objects;

/**
 * The value, confidence, and evidence notes for one ACE-U dimension.
 *
 * @param dimension the dimension represented by this score
 * @param value a finite value from {@code 0.0} through {@code 1.0}
 * @param confidence a finite confidence from {@code 0.0} through {@code 1.0}
 * @param contributions human-readable notes about the evidence used for the score
 */
public record DimensionScore(Dimension dimension, double value, double confidence, List<String> contributions) {
    /**
     * Creates a dimension score and copies the contribution list.
     *
     * @throws NullPointerException if {@code dimension} or {@code contributions} is null
     * @throws IllegalArgumentException if {@code value} or {@code confidence} is outside {@code [0,1]}
     */
    public DimensionScore {
        Objects.requireNonNull(dimension); Objects.requireNonNull(contributions);
        unit(value); unit(confidence); contributions = List.copyOf(contributions);
    }
    private static void unit(double v) { if (!Double.isFinite(v) || v < 0 || v > 1) throw new IllegalArgumentException("expected value in [0,1]"); }
}
