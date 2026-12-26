package com.nearme.api.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-secret-key-for-nearme-unit-tests-at-least-32-bytes";

    @Test
    void generatesAndValidatesToken() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);
        UserDetails user = new User("alex@example.com", "hashed", List.of());

        String token = jwtService.generateToken(user.getUsername());

        assertEquals("alex@example.com", jwtService.extractSubject(token));
        assertTrue(jwtService.isTokenValid(token, user));
    }

    @Test
    void rejectsExpiredOrMismatchedToken() {
        JwtService jwtService = new JwtService(TEST_SECRET, -1_000L);
        UserDetails alex = new User("alex@example.com", "hashed", List.of());
        UserDetails other = new User("sam@example.com", "hashed", List.of());

        String token = jwtService.generateToken(alex.getUsername());

        assertFalse(jwtService.isTokenValid(token, alex));
        assertFalse(jwtService.isTokenValid(token, other));
    }
}
