# Synthetic ACE-U evidence examples

The examples below are fictional. They demonstrate how a caller can keep the
four ACE-U dimensions separate; they do not establish identity, character,
suitability, or an overall level of trust.

```java
var evidence = List.of(
    new AceUScorer.SignalEvidence(
        "synthetic-key-proof", new SignalOutcome.Verified(),
        Map.of(Dimension.AUTHENTICITY, 0.90),
        "A synthetic key challenge verified for the demo issuer"),
    new AceUScorer.SignalEvidence(
        "synthetic-work-sample", new SignalOutcome.Verified(),
        Map.of(Dimension.CREDIBILITY, 0.80),
        "A fictional work sample passed caller-defined checks"),
    new AceUScorer.SignalEvidence(
        "synthetic-peer-feedback",
        new SignalOutcome.Inferred("fictional peer report", 0.50),
        Map.of(Dimension.EMPATHY, 0.70),
        "Fictional peer feedback was mapped with limited confidence"),
    new AceUScorer.SignalEvidence(
        "synthetic-portfolio", new SignalOutcome.Verified(),
        Map.of(Dimension.UNIQUENESS, 0.60),
        "A fictional portfolio matched a caller-defined novelty signal"));

var profile = new AceUScorer(Map.of(
    Dimension.AUTHENTICITY, 1d,
    Dimension.CREDIBILITY, 1d,
    Dimension.EMPATHY, 1d,
    Dimension.UNIQUENESS, 1d)).score(evidence);
```

Each item contributes only to the dimension named in its map:

| Synthetic signal | Dimension | Contribution |
|---|---|---|
| Key challenge | Authenticity | The verified value contributes at full confidence. |
| Work sample | Credibility | The verified value contributes at full confidence. |
| Peer feedback | Empathy | The value is retained with the explicit `0.50` inferred confidence. |
| Portfolio | Uniqueness | The verified value contributes at full confidence. |

Callers may map one piece of evidence to multiple dimensions, but should explain
every mapping. `AceUScorer` returns a four-axis `AceUProfile`; it intentionally
does not calculate a total, average, ranking, or aggregate score.

`Unverifiable` evidence contributes neither a value nor confidence for the
affected dimension. `Invalid` evidence is excluded from the profile and
recorded in the result's exclusion list.
