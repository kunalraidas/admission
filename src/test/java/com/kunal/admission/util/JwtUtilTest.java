package com.kunal.admission.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET = "unit-test-secret-key-that-is-at-least-32-bytes";

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = newJwtUtil(SECRET);
    }

    private static JwtUtil newJwtUtil(String secret) {
        JwtUtil util = new JwtUtil();
        ReflectionTestUtils.setField(util, "secretKey", secret);
        return util;
    }

    @Test
    void generatedTokenCarriesEmailAndRole() {
        String token = jwtUtil.generateToken("ravi@example.com", "APPLICANT");

        assertThat(jwtUtil.isTokenValid(token)).isTrue();
        assertThat(jwtUtil.extractEmail(token)).isEqualTo("ravi@example.com");
        assertThat(jwtUtil.extractRole(token)).isEqualTo("APPLICANT");
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtUtil.generateToken("ravi@example.com", "APPLICANT");
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");

        assertThat(jwtUtil.isTokenValid(tampered)).isFalse();
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String foreign = newJwtUtil("a-completely-different-secret-key-of-32-bytes")
                .generateToken("attacker@example.com", "ADMIN");

        assertThat(jwtUtil.isTokenValid(foreign)).isFalse();
    }

    @Test
    void garbageIsRejected() {
        assertThat(jwtUtil.isTokenValid("not-a-jwt")).isFalse();
    }
}
