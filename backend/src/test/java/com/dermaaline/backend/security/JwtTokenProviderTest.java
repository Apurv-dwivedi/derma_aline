package com.dermaaline.backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

public class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        // Inject synthetic unit-test-only key (never a real or production secret)
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtSecret", "SyntheticUnitTestSigningKeyForJUnitValidation1234567890");
        ReflectionTestUtils.setField(jwtTokenProvider, "jwtExpirationDate", 86400000L); // 1 day
        jwtTokenProvider.init();
    }

    @Test
    public void testGenerateAndValidateToken() {
        Authentication authentication = new UsernamePasswordAuthenticationToken("patient@test.com", "password", Collections.emptyList());
        
        String token = jwtTokenProvider.generateToken(authentication);
        
        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));
        assertEquals("patient@test.com", jwtTokenProvider.getUsername(token));
    }

    @Test
    public void testInvalidTokenRejection() {
        String invalidToken = "eyJhbGciOiJIUzI1NiJ9.InvalidPayload.Signature";
        assertFalse(jwtTokenProvider.validateToken(invalidToken));
    }

    @Test
    public void testTokenVersionClaimRoundTrip() {
        Authentication authentication = new UsernamePasswordAuthenticationToken("staff@test.com", "password", Collections.emptyList());
        String defaultToken = jwtTokenProvider.generateToken(authentication);
        String bumpedToken = jwtTokenProvider.generateToken(authentication, 4L);

        assertEquals(0L, jwtTokenProvider.getTokenVersion(defaultToken));
        assertEquals(4L, jwtTokenProvider.getTokenVersion(bumpedToken));
    }

    @Test
    public void testWrongIssuerAndExpiredTokenRejected() {
        String wrongIssuerToken = io.jsonwebtoken.Jwts.builder()
                .setIssuer("wrong-issuer")
                .setSubject("admin@test.com")
                .setIssuedAt(new java.util.Date())
                .setExpiration(new java.util.Date(System.currentTimeMillis() + 60_000L))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(
                        "SyntheticUnitTestSigningKeyForJUnitValidation1234567890".getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                        io.jsonwebtoken.SignatureAlgorithm.HS256)
                .compact();
        assertFalse(jwtTokenProvider.validateToken(wrongIssuerToken));

        String expiredToken = io.jsonwebtoken.Jwts.builder()
                .setIssuer("derma-aline-api")
                .setSubject("admin@test.com")
                .setIssuedAt(new java.util.Date(System.currentTimeMillis() - 120_000L))
                .setExpiration(new java.util.Date(System.currentTimeMillis() - 60_000L))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(
                        "SyntheticUnitTestSigningKeyForJUnitValidation1234567890".getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                        io.jsonwebtoken.SignatureAlgorithm.HS256)
                .compact();
        assertFalse(jwtTokenProvider.validateToken(expiredToken));
    }
}