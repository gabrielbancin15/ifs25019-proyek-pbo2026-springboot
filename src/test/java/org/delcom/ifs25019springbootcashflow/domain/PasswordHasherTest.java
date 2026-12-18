package org.delcom.ifs25019springbootcashflow.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void bcryptHashIsSaltedAndMatches() {
        String first = PasswordHasher.hash("secret");
        String second = PasswordHasher.hash("secret");

        assertTrue(first.startsWith("$2"));
        assertTrue(PasswordHasher.matches("secret", first));
        assertFalse(PasswordHasher.matches("lain", first));
        // Salt acak: hash untuk password sama tidak boleh identik.
        assertNotEquals(first, second);
    }

    @Test
    void matchesRejectsBlankInputs() {
        String hash = PasswordHasher.hash("secret");

        assertFalse(PasswordHasher.matches(null, hash));
        assertFalse(PasswordHasher.matches("secret", null));
        assertFalse(PasswordHasher.matches("secret", ""));
    }
}
