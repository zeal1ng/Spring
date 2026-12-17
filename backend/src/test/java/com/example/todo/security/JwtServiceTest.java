package com.example.todo.security;

import com.example.todo.model.User;
import com.example.todo.model.UserRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-for-jwt-signing-32bytes-min!";

    @Test
    void generateToken_containsUsernameAndIsValid() {
        JwtService jwtService = new JwtService(SECRET, 60);
        User user = new User();
        user.setId(42L);
        user.setUsername("alice");
        user.setRole(UserRole.USER);

        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertTrue(jwtService.isValid(token));
        assertEquals("alice", jwtService.extractUsername(token));
    }

    @Test
    void isValid_returnsFalseForMalformedToken() {
        JwtService jwtService = new JwtService(SECRET, 60);

        assertFalse(jwtService.isValid("not-a-jwt"));
    }

    @Test
    void isValid_returnsFalseForExpiredToken() {
        JwtService jwtService = new JwtService(SECRET, -1);
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setRole(UserRole.USER);

        String token = jwtService.generateToken(user);

        assertFalse(jwtService.isValid(token));
        assertThrows(Exception.class, () -> jwtService.extractUsername(token));
    }

    @Test
    void tokenSignedWithDifferentSecret_isInvalid() {
        JwtService issuer = new JwtService(SECRET, 60);
        JwtService verifier = new JwtService("another-secret-key-for-jwt-signing-32bytes!", 60);
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setRole(UserRole.USER);

        String token = issuer.generateToken(user);

        assertFalse(verifier.isValid(token));
    }
}
