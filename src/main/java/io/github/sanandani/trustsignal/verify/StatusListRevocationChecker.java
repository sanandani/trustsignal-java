package io.github.sanandani.trustsignal.verify;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Caller-loaded, network-free revocation status list.
 *
 * <p>The UTF-8 line format is intentionally small and versioned:
 * <pre>
 * trustsignal-status-list-v1
 * issuedAt=2026-01-01T00:00:00Z
 * expiresAt=2026-01-02T00:00:00Z
 * key-id&lt;TAB&gt;claim-id
 * </pre>
 * The parser rejects malformed, duplicate, oversized, or out-of-order input.
 * The caller supplies the bytes, clock, limits, and stale-list behavior; this
 * class performs no I/O and never fetches a list. Callers must authenticate the supplied
 * bytes and verify their provenance before relying on any revocation result; this parser
 * checks syntax, bounds, and freshness only and does not verify a signature or issuer.
 */
public final class StatusListRevocationChecker implements RevocationChecker {
    private static final String HEADER = "trustsignal-status-list-v1";

    public enum StaleBehavior {
        /** Treat every claim as revoked while the list is outside its validity window. */
        FAIL_CLOSED,
        /** Treat no claim as revoked while stale; callers must accept this risk explicitly. */
        FAIL_OPEN
    }

    public record Limits(int maxBytes, int maxEntries, int maxFieldCharacters) {
        public static final Limits DEFAULT = new Limits(256 * 1024, 10_000, 256);

        public Limits {
            if (maxBytes < 1 || maxBytes > 1024 * 1024) {
                throw new IllegalArgumentException("maxBytes must be in [1, 1048576]");
            }
            if (maxEntries < 1 || maxEntries > 100_000) {
                throw new IllegalArgumentException("maxEntries must be in [1, 100000]");
            }
            if (maxFieldCharacters < 1 || maxFieldCharacters > 4096) {
                throw new IllegalArgumentException("maxFieldCharacters must be in [1, 4096]");
            }
        }
    }

    private final Clock clock;
    private final Instant issuedAt;
    private final Instant expiresAt;
    private final Set<Entry> revoked;
    private final StaleBehavior staleBehavior;

    private StatusListRevocationChecker(
            Clock clock,
            Instant issuedAt,
            Instant expiresAt,
            Set<Entry> revoked,
            StaleBehavior staleBehavior) {
        this.clock = clock;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
        this.revoked = Set.copyOf(revoked);
        this.staleBehavior = staleBehavior;
    }

    public static StatusListRevocationChecker parse(
            byte[] input, Clock clock, StaleBehavior staleBehavior) {
        return parse(input, clock, staleBehavior, Limits.DEFAULT);
    }

    public static StatusListRevocationChecker parse(
            byte[] input, Clock clock, StaleBehavior staleBehavior, Limits limits) {
        Objects.requireNonNull(input);
        Objects.requireNonNull(clock);
        Objects.requireNonNull(staleBehavior);
        Objects.requireNonNull(limits);
        if (input.length > limits.maxBytes()) throw new IllegalArgumentException("status list is too large");

        String text = new String(input, StandardCharsets.UTF_8);
        if (!java.util.Arrays.equals(text.getBytes(StandardCharsets.UTF_8), input)) {
            throw new IllegalArgumentException("status list is not valid UTF-8");
        }
        String[] lines = text.split("\\n", -1);
        if (lines.length < 3 || !HEADER.equals(stripCarriageReturn(lines[0]))) {
            throw new IllegalArgumentException("unsupported status-list format");
        }
        Instant issuedAt = timestamp(lines[1], "issuedAt=");
        Instant expiresAt = timestamp(lines[2], "expiresAt=");
        if (expiresAt.isBefore(issuedAt)) {
            throw new IllegalArgumentException("status list expires before it is issued");
        }

        Set<Entry> entries = new HashSet<>();
        for (int index = 3; index < lines.length; index++) {
            String line = stripCarriageReturn(lines[index]);
            if (line.isEmpty() && index == lines.length - 1) continue;
            int separator = line.indexOf('\t');
            if (separator <= 0 || separator != line.lastIndexOf('\t') || separator == line.length() - 1) {
                throw new IllegalArgumentException("invalid entry at line " + (index + 1));
            }
            String keyId = line.substring(0, separator);
            String claimId = line.substring(separator + 1);
            validateField(keyId, limits, index);
            validateField(claimId, limits, index);
            if (!entries.add(new Entry(keyId, claimId))) {
                throw new IllegalArgumentException("duplicate entry at line " + (index + 1));
            }
            if (entries.size() > limits.maxEntries()) {
                throw new IllegalArgumentException("status list has too many entries");
            }
        }
        return new StatusListRevocationChecker(clock, issuedAt, expiresAt, entries, staleBehavior);
    }

    @Override
    public boolean isRevoked(String keyId, String claimId) {
        Objects.requireNonNull(keyId);
        Objects.requireNonNull(claimId);
        if (!isFresh()) return staleBehavior == StaleBehavior.FAIL_CLOSED;
        return revoked.contains(new Entry(keyId, claimId));
    }

    public boolean isFresh() {
        Instant now = clock.instant();
        return !now.isBefore(issuedAt) && !now.isAfter(expiresAt);
    }

    public Instant issuedAt() { return issuedAt; }
    public Instant expiresAt() { return expiresAt; }
    public int entryCount() { return revoked.size(); }

    private static Instant timestamp(String line, String prefix) {
        line = stripCarriageReturn(line);
        if (!line.startsWith(prefix) || line.length() == prefix.length()) {
            throw new IllegalArgumentException("missing " + prefix.substring(0, prefix.length() - 1));
        }
        try {
            return Instant.parse(line.substring(prefix.length()));
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException("invalid " + prefix.substring(0, prefix.length() - 1), exception);
        }
    }

    private static void validateField(String value, Limits limits, int index) {
        if (value.length() > limits.maxFieldCharacters()) {
            throw new IllegalArgumentException("entry field is too long at line " + (index + 1));
        }
        if (value.codePoints().anyMatch(codePoint -> Character.isISOControl(codePoint))) {
            throw new IllegalArgumentException("entry contains a control character at line " + (index + 1));
        }
    }

    private static String stripCarriageReturn(String line) {
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }

    private record Entry(String keyId, String claimId) { }
}
