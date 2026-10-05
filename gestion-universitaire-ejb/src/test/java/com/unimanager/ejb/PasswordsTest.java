package com.unimanager.ejb;

import com.unimanager.ejb.util.Passwords;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordsTest {

    @Test
    void hashBcryptAuFormatModularCrypt() {
        String hash = Passwords.hash("Secret123!");
        // $2a$ : format lu par le modular-crypt-mapper du jdbc-realm Elytron
        assertTrue(hash.startsWith("$2a$12$"), hash);
        assertTrue(Passwords.verify("Secret123!", hash));
        assertFalse(Passwords.verify("autre", hash));
    }

    @Test
    void verifyRefuseLesValeursInvalides() {
        assertFalse(Passwords.verify(null, "x"));
        assertFalse(Passwords.verify("a", null));
        assertFalse(Passwords.verify("a", "pas-un-hash"));
    }

    @Test
    void motDePasseTemporaire() {
        String a = Passwords.generateTemporary();
        assertEquals(12, a.length());
        assertNotEquals(a, Passwords.generateTemporary());
    }
}
