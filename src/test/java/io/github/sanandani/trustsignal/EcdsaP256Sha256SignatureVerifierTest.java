package io.github.sanandani.trustsignal;

import io.github.sanandani.trustsignal.model.Claim;
import io.github.sanandani.trustsignal.model.SignedClaim;
import io.github.sanandani.trustsignal.verify.Ed25519SignatureVerifier;
import io.github.sanandani.trustsignal.verify.EcdsaP256Sha256SignatureVerifier;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EcdsaP256Sha256SignatureVerifierTest {
    private static final Claim CLAIM = new Claim(
            "synthetic-id", "synthetic-subject", "synthetic statement",
            Instant.parse("2026-01-01T00:00:00Z"),
            Instant.parse("2027-01-01T00:00:00Z"));

    @Test void verifiesGeneratedP256Signature() throws Exception {
        KeyPair pair = keyPair("secp256r1");
        SignedClaim signed = sign(pair, CLAIM, "synthetic-key");
        assertTrue(new EcdsaP256Sha256SignatureVerifier(
                Map.of("synthetic-key", pair.getPublic())).verify(signed));
    }

    @Test void rejectsUnknownKeyTamperingAndWrongCurve() throws Exception {
        KeyPair pair = keyPair("secp256r1");
        SignedClaim signed = sign(pair, CLAIM, "synthetic-key");
        assertFalse(new EcdsaP256Sha256SignatureVerifier(Map.of()).verify(signed));

        Claim changed = new Claim(CLAIM.id(), CLAIM.subject(), "changed statement",
                CLAIM.issuedAt(), CLAIM.expiresAt());
        assertFalse(new EcdsaP256Sha256SignatureVerifier(Map.of("synthetic-key", pair.getPublic()))
                .verify(new SignedClaim(changed, signed.signature(), signed.keyId())));

        KeyPair p384 = keyPair("secp384r1");
        SignedClaim p384Signed = sign(p384, CLAIM, "p384-key");
        assertFalse(new EcdsaP256Sha256SignatureVerifier(Map.of("p384-key", p384.getPublic()))
                .verify(p384Signed));
    }

    private static KeyPair keyPair(String curve) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec(curve));
        return generator.generateKeyPair();
    }

    private static SignedClaim sign(KeyPair pair, Claim claim, String keyId) throws Exception {
        SignedClaim unsigned = new SignedClaim(claim, new byte[0], keyId);
        Signature signer = Signature.getInstance("SHA256withECDSA");
        signer.initSign(pair.getPrivate());
        signer.update(Ed25519SignatureVerifier.canonical(unsigned)
                .getBytes(StandardCharsets.UTF_8));
        return new SignedClaim(claim, signer.sign(), keyId);
    }
}
