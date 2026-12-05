package com.project.crisisresponse.auth;

import com.project.crisisresponse.auth.jwt.JwtProperties;
import com.project.crisisresponse.auth.jwt.JwtService;
import com.project.crisisresponse.auth.security.AppUserPrincipal;
import com.project.crisisresponse.user.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-with-more-than-32-characters";

    private final AppUserPrincipal principal = new AppUserPrincipal(
            UUID.randomUUID(), "coordinator@test.local", "hash", "Coordinator", true,
            Set.of(Role.RESPONSE_COORDINATOR));

    @Test
    void generatedTokenCanBeParsedAndContainsSubjectAndRoles() {
        JwtService service = new JwtService(new JwtProperties(SECRET, 60));

        Claims claims = service.parse(service.generateToken(principal));

        assertThat(claims.getSubject()).isEqualTo("coordinator@test.local");
        assertThat(claims.get("uid", String.class)).isEqualTo(principal.getId().toString());
        assertThat(claims.get("roles")).asList().containsExactly("RESPONSE_COORDINATOR");
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService service = new JwtService(new JwtProperties(SECRET, 60));
        String token = service.generateToken(principal);
        String tampered = token.substring(0, token.length() - 2) + "xx";

        assertThatThrownBy(() -> service.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService issuer = new JwtService(new JwtProperties("a-completely-different-secret-with-32-plus-chars", 60));
        JwtService verifier = new JwtService(new JwtProperties(SECRET, 60));

        String token = issuer.generateToken(principal);

        assertThatThrownBy(() -> verifier.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService service = new JwtService(new JwtProperties(SECRET, -1));

        String token = service.generateToken(principal);

        assertThatThrownBy(() -> service.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void shortSecretFailsFast() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 60)))
                .isInstanceOf(IllegalStateException.class);
    }
}
