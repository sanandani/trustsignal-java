package io.github.sanandani.trustsignal.codec;

import io.github.sanandani.trustsignal.model.Claim;
import io.github.sanandani.trustsignal.model.SignedClaim;

import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Versioned JSON codec for claims.
 *
 * <p>Canonical output uses UTF-8 JSON, version {@value #VERSION}, no insignificant
 * whitespace, the field order shown by the encoder, UTC {@link Instant} text, and
 * unpadded base64url signatures. Object keys are unique and unknown keys are rejected.
 */
public final class ClaimJsonCodec {
    public static final int VERSION = 1;

    private static final Set<String> CLAIM_KEYS = Set.of(
            "version", "id", "subject", "statement", "issuedAt", "expiresAt");
    private static final Set<String> SIGNED_KEYS = Set.of(
            "version", "claim", "signature", "keyId");

    private ClaimJsonCodec() { }

    public static String encode(Claim claim) {
        return "{\"version\":" + VERSION
                + ",\"id\":" + quote(claim.id())
                + ",\"subject\":" + quote(claim.subject())
                + ",\"statement\":" + quote(claim.statement())
                + ",\"issuedAt\":" + quote(claim.issuedAt().toString())
                + ",\"expiresAt\":" + quote(claim.expiresAt().toString()) + "}";
    }

    public static String encode(SignedClaim signedClaim) {
        String signature = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(signedClaim.signature());
        return "{\"version\":" + VERSION
                + ",\"claim\":" + encode(signedClaim.claim())
                + ",\"signature\":" + quote(signature)
                + ",\"keyId\":" + quote(signedClaim.keyId()) + "}";
    }

    public static Claim decodeClaim(String json) {
        Map<String, Object> object = new Parser(json).parse();
        requireKeys(object, CLAIM_KEYS);
        requireVersion(object);
        try {
            return new Claim(
                    string(object, "id"),
                    string(object, "subject"),
                    string(object, "statement"),
                    Instant.parse(string(object, "issuedAt")),
                    Instant.parse(string(object, "expiresAt")));
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException("invalid claim timestamp", exception);
        }
    }

    public static SignedClaim decodeSignedClaim(String json) {
        Map<String, Object> object = new Parser(json).parse();
        requireKeys(object, SIGNED_KEYS);
        requireVersion(object);
        Object nested = object.get("claim");
        if (!(nested instanceof Map<?, ?> rawClaim)) {
            throw new IllegalArgumentException("claim must be an object");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> claimObject = (Map<String, Object>) rawClaim;
        requireKeys(claimObject, CLAIM_KEYS);
        requireVersion(claimObject);
        Claim claim;
        try {
            claim = new Claim(
                    string(claimObject, "id"),
                    string(claimObject, "subject"),
                    string(claimObject, "statement"),
                    Instant.parse(string(claimObject, "issuedAt")),
                    Instant.parse(string(claimObject, "expiresAt")));
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException("invalid claim timestamp", exception);
        }
        byte[] signature;
        try {
            signature = Base64.getUrlDecoder().decode(string(object, "signature"));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("invalid base64url signature", exception);
        }
        return new SignedClaim(claim, signature, string(object, "keyId"));
    }

    private static void requireVersion(Map<String, Object> object) {
        if (!Integer.valueOf(VERSION).equals(object.get("version"))) {
            throw new IllegalArgumentException("unsupported or missing version");
        }
    }

    private static void requireKeys(Map<String, Object> object, Set<String> expected) {
        if (!object.keySet().equals(expected)) {
            throw new IllegalArgumentException("object fields do not match schema");
        }
    }

    private static String string(Map<String, Object> object, String key) {
        Object value = object.get(key);
        if (!(value instanceof String text)) {
            throw new IllegalArgumentException(key + " must be a string");
        }
        return text;
    }

    private static String quote(String value) {
        StringBuilder output = new StringBuilder(value.length() + 2).append('"');
        value.codePoints().forEach(codePoint -> {
            switch (codePoint) {
                case '"' -> output.append("\\\"");
                case '\\' -> output.append("\\\\");
                case '\b' -> output.append("\\b");
                case '\f' -> output.append("\\f");
                case '\n' -> output.append("\\n");
                case '\r' -> output.append("\\r");
                case '\t' -> output.append("\\t");
                default -> {
                    if (codePoint < 0x20) output.append(String.format("\\u%04x", codePoint));
                    else output.appendCodePoint(codePoint);
                }
            }
        });
        return output.append('"').toString();
    }

    private static final class Parser {
        private final String input;
        private int position;

        private Parser(String input) {
            if (input == null) throw new IllegalArgumentException("JSON is required");
            this.input = input;
        }

        private Map<String, Object> parse() {
            skipWhitespace();
            Map<String, Object> value = object();
            skipWhitespace();
            if (position != input.length()) throw error("trailing content");
            return value;
        }

        private Map<String, Object> object() {
            expect('{');
            skipWhitespace();
            Map<String, Object> values = new LinkedHashMap<>();
            if (take('}')) return values;
            while (true) {
                skipWhitespace();
                String key = string();
                skipWhitespace();
                expect(':');
                skipWhitespace();
                Object value = peek('{') ? object() : peek('"') ? string() : integer();
                if (values.putIfAbsent(key, value) != null) throw error("duplicate key");
                skipWhitespace();
                if (take('}')) return values;
                expect(',');
            }
        }

        private int integer() {
            int start = position;
            take('-');
            if (position == input.length() || input.charAt(position) < '0' || input.charAt(position) > '9') {
                throw error("expected integer");
            }
            if (input.charAt(position) == '0') {
                position++;
                if (position < input.length() && input.charAt(position) >= '0' && input.charAt(position) <= '9') {
                    throw error("leading zero in integer");
                }
            } else {
                while (position < input.length() && input.charAt(position) >= '0' && input.charAt(position) <= '9') position++;
            }
            try {
                return Integer.parseInt(input.substring(start, position));
            } catch (NumberFormatException exception) {
                throw error("invalid integer");
            }
        }

        private String string() {
            expect('"');
            StringBuilder value = new StringBuilder();
            while (position < input.length()) {
                char character = input.charAt(position++);
                if (character == '"') return value.toString();
                if (character < 0x20) throw error("unescaped control character");
                if (character != '\\') {
                    value.append(character);
                    continue;
                }
                if (position == input.length()) throw error("unfinished escape");
                char escape = input.charAt(position++);
                switch (escape) {
                    case '"', '\\', '/' -> value.append(escape);
                    case 'b' -> value.append('\b');
                    case 'f' -> value.append('\f');
                    case 'n' -> value.append('\n');
                    case 'r' -> value.append('\r');
                    case 't' -> value.append('\t');
                    case 'u' -> value.append(unicode());
                    default -> throw error("invalid escape");
                }
            }
            throw error("unterminated string");
        }

        private char unicode() {
            if (position + 4 > input.length()) throw error("short unicode escape");
            try {
                char value = (char) Integer.parseInt(input.substring(position, position + 4), 16);
                position += 4;
                return value;
            } catch (NumberFormatException exception) {
                throw error("invalid unicode escape");
            }
        }

        private void skipWhitespace() {
            while (position < input.length()) {
                char character = input.charAt(position);
                if (character != ' ' && character != '\t' && character != '\n' && character != '\r') return;
                position++;
            }
        }

        private boolean peek(char expected) {
            return position < input.length() && input.charAt(position) == expected;
        }

        private boolean take(char expected) {
            if (!peek(expected)) return false;
            position++;
            return true;
        }

        private void expect(char expected) {
            if (!take(expected)) throw error("expected '" + expected + "'");
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at position " + position);
        }
    }
}
