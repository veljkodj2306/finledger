package com.finledger.security;

import com.finledger.user.User;
import com.finledger.user.UserRole;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-secret-key-for-finledger-jwt-unit-tests-2026";

    private final JwtService jwtService = new JwtService(
            new JwtProperties(TEST_SECRET, 900_000L)
    );


    @Test
    void generateAndParse_shouldReturnAuthenticatedUser_whenTokenIsValid() {


        User user = createUser();


        String token = jwtService.generateAccessToken(user);
        AuthenticatedUser parsed = jwtService.parseAccessToken(token);

        assertThat(parsed.id()).isEqualTo(5L);
        assertThat(parsed.email()).isEqualTo("ana@finledger.com");
        assertThat(parsed.role()).isEqualTo(UserRole.USER);

    }

    @Test
    void parseAccessToken_shouldThrowJwtException_whenTokenIsTampered() {


        User user = createUser();
        String token = jwtService.generateAccessToken(user);

        String[] parts = token.split("\\.");

        String fakeSignature = (parts[2].startsWith("a") ? "b" : "a") + parts[2].substring(1);
        String tampered = parts[0] + "." + parts[1] + "." + fakeSignature;
        assertThatThrownBy(() -> jwtService.parseAccessToken(tampered)).isInstanceOf(JwtException.class);

    }

    @Test
    void parseAccessToken_shouldThrowExpiredJwtException_whenTokenIsExpired() {

        JwtProperties props = new JwtProperties(TEST_SECRET, -1000L);
        JwtService service = new JwtService(props);

        User user = createUser();

        String token = service.generateAccessToken(user);

        assertThatThrownBy(() -> service.parseAccessToken(token)).isInstanceOf(ExpiredJwtException.class);

    }

    private User createUser() {
        User user = new User("ana@finledger.com", "hash", UserRole.USER, "Ana");
        ReflectionTestUtils.setField(user, "id", 5L);

        return user;

    }

}
