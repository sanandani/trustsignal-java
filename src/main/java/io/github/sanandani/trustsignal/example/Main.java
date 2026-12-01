package io.github.sanandani.trustsignal.example;

import io.github.sanandani.trustsignal.model.*;
import io.github.sanandani.trustsignal.score.AceUScorer;
import io.github.sanandani.trustsignal.verify.SignalVerifier;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

/** Synthetic composition-root example. */
public final class Main {
    private Main() { }
    public static void main(String[] args) {
        var now = Instant.parse("2026-01-15T12:00:00Z");
        var claim = new Claim("demo-claim", "synthetic-subject", "Completed the example assessment", now.minusSeconds(60), now.plusSeconds(300));
        var signed = new SignedClaim(claim, new byte[]{1, 2, 3}, "demo-issuer");
        var verifier = SignalVerifier.composed(
                Clock.fixed(now, ZoneOffset.UTC),
                candidate -> candidate.signature().length > 0,
                keyId -> keyId.equals("demo-issuer"),
                (keyId, claimId) -> false);
        var outcome = verifier.verify(signed);

        var scorer = new AceUScorer(Map.of(Dimension.AUTHENTICITY, 1d, Dimension.CREDIBILITY, 1d, Dimension.EMPATHY, 1d, Dimension.UNIQUENESS, 1d));
        var evidence = new AceUScorer.SignalEvidence(claim.id(), outcome, Map.of(Dimension.AUTHENTICITY, .9, Dimension.CREDIBILITY, .8, Dimension.EMPATHY, .7, Dimension.UNIQUENESS, .6), "synthetic example evidence");
        var result = scorer.score(java.util.List.of(evidence));
        System.out.println("verification=" + outcome.getClass().getSimpleName());
        result.profile().dimensions().forEach((dimension, score) -> System.out.println(dimension + "=" + score.value() + " confidence=" + score.confidence()));
    }
}
