package com.onepercent.onepercent_api.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private String token;

    @BeforeEach
    void setUp() {

        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret",
                "ThisIsAVeryLongSecretKeyThatIsAtLeast256BitsLongForHmacSha256Algorithm!!");
        ReflectionTestUtils.setField(jwtService, "expiration", 86400000L);

        token = jwtService.generateToken("juri@example.com");

    }

    @Test
    void generateToken_returnsANewToken() {

        assertThat(token).isNotEmpty();
    }

    @Test
    void extractEmail_returnsCorrectEmail() {

        String email = jwtService.extractEmail(token);

        assertThat(email).isEqualTo("juri@example.com");
    }

    @Test
    void isTokenValid_whenTokenIsValid_returnsTrue() {

        assertThat(jwtService.isTokenValid(token)).isTrue();
    }

    @Test
    void isTokenValid_whenTokenIsNotValid_returnsFalse() {

        String tampered = token.substring(0, token.length() - 5) + "XXXXX";

        assertThat(jwtService.isTokenValid(tampered)).isFalse();
    }

    @Test
    void isTokenValid_whenTokenIsExpired_returnsFalse() {
        // set expiration to negative so token is already expired
        ReflectionTestUtils.setField(jwtService, "expiration", -1000L);
        String expiredToken = jwtService.generateToken("juri@example.com");

        assertThat(jwtService.isTokenValid(expiredToken)).isFalse();
    }
}