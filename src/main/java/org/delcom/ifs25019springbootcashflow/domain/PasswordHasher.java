package org.delcom.ifs25019springbootcashflow.domain;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Hash password memakai BCrypt (salt otomatis + adaptive).
 * SHA-256/MD5 tidak dipakai karena terlalu cepat dan rentan brute-force.
 */
public final class PasswordHasher {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    public static boolean matches(String rawPassword, String passwordHash) {
        if (rawPassword == null || passwordHash == null || passwordHash.isBlank()) {
            return false;
        }
        return ENCODER.matches(rawPassword, passwordHash);
    }
}
