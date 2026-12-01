package io.github.sanandani.trustsignal;

import io.github.sanandani.trustsignal.verify.StatusListRevocationChecker;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatusListRevocationCheckerTest {
    private static final String LIST = """
            trustsignal-status-list-v1
            issuedAt=2026-01-01T00:00:00Z
            expiresAt=2026-01-02T00:00:00Z
            key-1\tclaim-1
            key-2\tclaim-2
            """;

    @Test void readsExactRevocationEntriesWhileFresh() {
        var checker = parse(LIST, "2026-01-01T12:00:00Z",
                StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED);
        assertTrue(checker.isFresh());
        assertTrue(checker.isRevoked("key-1", "claim-1"));
        assertFalse(checker.isRevoked("key-1", "claim-2"));
        assertEquals(2, checker.entryCount());
    }

    @Test void staleBehaviorIsExplicit() {
        var closed = parse(LIST, "2026-01-03T00:00:00Z",
                StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED);
        var open = parse(LIST, "2026-01-03T00:00:00Z",
                StatusListRevocationChecker.StaleBehavior.FAIL_OPEN);
        assertFalse(closed.isFresh());
        assertTrue(closed.isRevoked("unknown", "unknown"));
        assertFalse(open.isRevoked("key-1", "claim-1"));
    }

    @Test void rejectsMalformedDuplicateAndBoundedInput() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
        assertThrows(IllegalArgumentException.class, () ->
                StatusListRevocationChecker.parse("bad".getBytes(StandardCharsets.UTF_8), clock,
                        StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED));
        assertThrows(IllegalArgumentException.class, () ->
                StatusListRevocationChecker.parse((LIST + "key-1\tclaim-1\n").getBytes(StandardCharsets.UTF_8),
                        clock, StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED));
        assertThrows(IllegalArgumentException.class, () ->
                StatusListRevocationChecker.parse(LIST.getBytes(StandardCharsets.UTF_8), clock,
                        StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED,
                        new StatusListRevocationChecker.Limits(20, 10, 32)));
        assertThrows(IllegalArgumentException.class, () ->
                StatusListRevocationChecker.parse(LIST.getBytes(StandardCharsets.UTF_8), clock,
                        StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED,
                        new StatusListRevocationChecker.Limits(4096, 1, 32)));
    }

    @Test void rejectsBadTimestampsOrderingAndMalformedEntries() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
        var behavior = StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED;
        assertThrows(IllegalArgumentException.class, () -> StatusListRevocationChecker.parse(
                LIST.replace("issuedAt=2026-01-01T00:00:00Z", "issuedAt=bad").getBytes(StandardCharsets.UTF_8), clock, behavior));
        assertThrows(IllegalArgumentException.class, () -> StatusListRevocationChecker.parse(
                LIST.replace("expiresAt=2026-01-02T00:00:00Z", "expiresAt=2025-12-31T00:00:00Z").getBytes(StandardCharsets.UTF_8), clock, behavior));
        assertThrows(IllegalArgumentException.class, () -> StatusListRevocationChecker.parse(
                (LIST + "missing-separator\n").getBytes(StandardCharsets.UTF_8), clock, behavior));
        assertThrows(IllegalArgumentException.class, () -> StatusListRevocationChecker.parse(
                (LIST + "key\tclaim\textra\n").getBytes(StandardCharsets.UTF_8), clock, behavior));
        assertThrows(IllegalArgumentException.class, () -> StatusListRevocationChecker.parse(
                (LIST + "\tclaim\n").getBytes(StandardCharsets.UTF_8), clock, behavior));
        assertThrows(IllegalArgumentException.class, () -> StatusListRevocationChecker.parse(
                (LIST + "key\t\n").getBytes(StandardCharsets.UTF_8), clock, behavior));
    }

    @Test void enforcesFieldBytesEncodingAndLimitConstructorBounds() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC);
        var behavior = StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED;
        assertThrows(IllegalArgumentException.class, () -> StatusListRevocationChecker.parse(
                LIST.getBytes(StandardCharsets.UTF_8), clock, behavior,
                new StatusListRevocationChecker.Limits(4096, 10, 3)));
        assertThrows(IllegalArgumentException.class, () -> StatusListRevocationChecker.parse(
                new byte[]{(byte) 0xc3, (byte) 0x28}, clock, behavior));
        assertThrows(IllegalArgumentException.class, () -> new StatusListRevocationChecker.Limits(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new StatusListRevocationChecker.Limits(1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new StatusListRevocationChecker.Limits(1, 1, 0));
        assertThrows(NullPointerException.class, () -> StatusListRevocationChecker.parse(null, clock, behavior));
        assertThrows(NullPointerException.class, () -> StatusListRevocationChecker.parse(
                LIST.getBytes(StandardCharsets.UTF_8), null, behavior));
        assertThrows(NullPointerException.class, () -> StatusListRevocationChecker.parse(
                LIST.getBytes(StandardCharsets.UTF_8), clock, null));
    }

    @Test void freshnessIncludesBothValidityEndpoints() {
        var issuedBoundary = parse(LIST, "2026-01-01T00:00:00Z",
                StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED);
        var expiryBoundary = parse(LIST, "2026-01-02T00:00:00Z",
                StatusListRevocationChecker.StaleBehavior.FAIL_CLOSED);
        assertTrue(issuedBoundary.isFresh());
        assertTrue(expiryBoundary.isFresh());
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), issuedBoundary.issuedAt());
        assertEquals(Instant.parse("2026-01-02T00:00:00Z"), expiryBoundary.expiresAt());
    }

    private static StatusListRevocationChecker parse(
            String text, String now, StatusListRevocationChecker.StaleBehavior behavior) {
        return StatusListRevocationChecker.parse(text.getBytes(StandardCharsets.UTF_8),
                Clock.fixed(Instant.parse(now), ZoneOffset.UTC), behavior);
    }
}
