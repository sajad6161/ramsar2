package com.example.amlak;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class AccessKeyManager {

    private static final String SECRET =
            "Amlak-Offline-Activation-V2-2027-New-Key";

    private static final String CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final SecureRandom RANDOM = new SecureRandom();

    private AccessKeyManager() {}

    public static String signPhone(String phone) {
        try {
            if (phone == null || phone.trim().isEmpty()) {
                return null;
            }

            String number = phone.trim();
            String nonce = randomChars(2);
            String tag = createTag(number, nonce);

            if (tag == null) return null;

            return nonce + tag;

        } catch (Exception e) {
            return null;
        }
    }

    public static boolean verifyPhone(
            String phone, String code, String ignored) {

        try {
            if (phone == null || code == null) return false;

            String number = phone.trim();
            String value = code.trim().toUpperCase();

            if (value.length() != 8) return false;

            String nonce = value.substring(0, 2);
            String expected = createTag(number, nonce);

            if (expected == null) return false;

            return expected.equals(value.substring(2));

        } catch (Exception e) {
            return false;
        }
    }

    private static String createTag(String phone, String nonce) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                    SECRET.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"));

            byte[] hash = mac.doFinal(
                    ("AMLAK-V2|" + phone + "|" + nonce)
                            .getBytes(StandardCharsets.UTF_8));

            return encodeHash(hash);

        } catch (Exception e) {
            return null;
        }
    }

    private static String encodeHash(byte[] hash) {
        StringBuilder result = new StringBuilder();

        int buffer = 0;
        int bits = 0;

        for (byte b : hash) {
            buffer = (buffer << 8) | (b & 255);
            bits += 8;

            while (bits >= 5 && result.length() < 6) {
                bits -= 5;
                int index = (buffer >> bits) & 31;
                result.append(CHARS.charAt(index));
            }

            if (result.length() == 6) break;
        }

        return result.toString();
    }

    private static String randomChars(int count) {
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < count; i++) {
            result.append(CHARS.charAt(
                    RANDOM.nextInt(CHARS.length())));
        }

        return result.toString();
    }
}
