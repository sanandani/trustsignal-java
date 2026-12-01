package io.github.sanandani.trustsignal.model;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable four-axis profile. Deliberately exposes no aggregate score.
 *
 * @param dimensions exactly one matching score for each {@link Dimension}
 */
public record AceUProfile(Map<Dimension, DimensionScore> dimensions) {
    /**
     * Creates a profile and defensively copies its dimension map.
     *
     * @throws NullPointerException if the map, a dimension, or a score is null
     * @throws IllegalArgumentException if a dimension is missing or a score names another dimension
     */
    public AceUProfile {
        Objects.requireNonNull(dimensions);
        EnumMap<Dimension, DimensionScore> copy = new EnumMap<>(Dimension.class);
        copy.putAll(dimensions);
        if (copy.size() != Dimension.values().length) throw new IllegalArgumentException("exactly four dimensions are required");
        for (Dimension d : Dimension.values()) if (!copy.containsKey(d) || copy.get(d).dimension() != d) throw new IllegalArgumentException("missing or mismatched " + d);
        dimensions = Map.copyOf(copy);
    }
}
