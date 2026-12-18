package com.warehouse.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AuthServiceTest {

    @Test
    void hashShouldBeDeterministic() {
        assertEquals(AuthService.hash("admin"), AuthService.hash("admin"));
    }

    @Test
    void hashShouldDifferForDifferentPasswords() {
        assertNotEquals(AuthService.hash("admin"), AuthService.hash("admin2"));
    }

    @Test
    void hashShouldBeSha256Hex() {
        String hash = AuthService.hash("test");
        assertEquals(64, hash.length());
        assertTrue(hash.matches("[0-9a-f]+"));
    }

    @Test
    void hashShouldMatchKnownSha256() {
        // Известный SHA-256 от пустой строки
        assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                AuthService.hash(""));
    }
}