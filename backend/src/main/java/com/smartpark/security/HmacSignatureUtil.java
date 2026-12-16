package com.smartpark.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Cryptographic helpers for HMAC-SHA256 payment/webhook signature verification
 * and SHA-256 QR token hashing.
 */
public final class HmacSignatureUtil {

    private HmacSignatureUtil() {
    }

    public static String hmacSha256Hex(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC-SHA256 computation failed.", ex);
        }
    }

    public static boolean verifyHmacSha256(String payload, String expectedHex, String secret) {
        if (payload == null || expectedHex == null || secret == null || secret.isBlank()) {
            return false;
        }
        String computed = hmacSha256Hex(payload, secret);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                expectedHex.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 computation failed.", ex);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
