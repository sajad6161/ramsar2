package com.example.amlak;

import java.security.SecureRandom;

public final class AccessCode {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private AccessCode() {}

    public static String generate() {
        SecureRandom random = new SecureRandom();
        StringBuilder code = new StringBuilder();

        for (int i = 0; i < 10; i++) {
            code.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }

        return code.toString();
    }
}
