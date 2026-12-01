package io.github.sanandani.trustsignal.verify;

import io.github.sanandani.trustsignal.model.SignedClaim;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.util.Map;
import java.util.Objects;

/**
 * ECDSA P-256/SHA-256 verifier backed by the JDK's {@code SHA256withECDSA} implementation.
 *
 * <p>Callers supply JCA {@link ECPublicKey} instances on the NIST P-256
 * ({@code secp256r1}/{@code prime256v1}) curve, normally decoded from X.509
 * SubjectPublicKeyInfo bytes with {@code KeyFactory.getInstance("EC")}.
 * Signatures use the ASN.1 DER format expected by JCA, not the raw 64-byte
 * JOSE {@code R || S} representation. Unknown keys, wrong curves, malformed
 * signatures, and provider failures all fail closed.
 */
public final class EcdsaP256Sha256SignatureVerifier implements SignatureVerifier {
    private static final BigInteger P256_ORDER = new BigInteger(
            "FFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC632551", 16);
    private final Map<String, PublicKey> keys;

    public EcdsaP256Sha256SignatureVerifier(Map<String, PublicKey> keys) {
        this.keys = Map.copyOf(Objects.requireNonNull(keys));
    }

    @Override
    public boolean verify(SignedClaim signed) {
        PublicKey key = keys.get(signed.keyId());
        if (!(key instanceof ECPublicKey ecKey)
                || ecKey.getParams().getCurve().getField().getFieldSize() != 256
                || !P256_ORDER.equals(ecKey.getParams().getOrder())
                || ecKey.getParams().getCofactor() != 1) {
            return false;
        }
        try {
            Signature verifier = Signature.getInstance("SHA256withECDSA");
            verifier.initVerify(ecKey);
            verifier.update(Ed25519SignatureVerifier.canonical(signed)
                    .getBytes(StandardCharsets.UTF_8));
            return verifier.verify(signed.signature());
        } catch (GeneralSecurityException exception) {
            return false;
        }
    }
}
