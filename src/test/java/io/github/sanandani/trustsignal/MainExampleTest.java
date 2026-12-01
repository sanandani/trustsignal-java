package io.github.sanandani.trustsignal;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.sanandani.trustsignal.example.Main;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MainExampleTest {
    @Test
    void syntheticExampleVerifiesAndPrintsEveryDimension() {
        var output = new ByteArrayOutputStream();
        var original = System.out;
        try {
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            Main.main(new String[0]);
        } finally {
            System.setOut(original);
        }

        var rendered = output.toString(StandardCharsets.UTF_8);
        assertTrue(rendered.contains("verification=Verified"));
        assertTrue(rendered.contains("AUTHENTICITY=0.9 confidence=1.0"));
        assertTrue(rendered.contains("CREDIBILITY=0.8 confidence=1.0"));
        assertTrue(rendered.contains("EMPATHY=0.7 confidence=1.0"));
        assertTrue(rendered.contains("UNIQUENESS=0.6 confidence=1.0"));
    }
}
