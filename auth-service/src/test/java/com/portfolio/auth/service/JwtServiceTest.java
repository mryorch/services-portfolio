package com.portfolio.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class JwtServiceTest {

    private static final String SECRET = "test-secret-0123456789-0123456789-abcdef";

    private final SecretKey key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private final JwtService jwtService =
            new JwtService(new NimbusJwtEncoder(new ImmutableSecret<>(key)), Clock.systemUTC(), 60);

    private JwtDecoder decoderWith(SecretKey k) {
        return NimbusJwtDecoder.withSecretKey(k).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Test
    void generatedTokenCarriesSubjectIssuerRolesAndExpiration() {
        String token = jwtService.generateToken("alice");

        Jwt jwt = decoderWith(key).decode(token);

        assertThat(jwt.getSubject()).isEqualTo("alice");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(JwtService.ISSUER);
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("USER");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(60));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = jwtService.generateToken("alice");
        SecretKey otherKey = new SecretKeySpec(
                "another-secret-0123456789-0123456789-xyz".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

        assertThatThrownBy(() -> decoderWith(otherKey).decode(token)).isInstanceOf(BadJwtException.class);
    }

    @Test
    void expiresInSecondsMatchesConfiguration() {
        assertThat(jwtService.expiresInSeconds()).isEqualTo(3600);
    }
}
