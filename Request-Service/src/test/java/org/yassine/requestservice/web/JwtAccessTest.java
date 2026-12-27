package org.yassine.requestservice.web;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtAccessTest {

    @Test
    void projectManagerCanSelfAssign() {
        Jwt jwt = jwt("12", List.of("REQUEST_ASSIGN_SELF"));

        assertDoesNotThrow(() -> JwtAccess.requireProjectManagerAssignment(12L, jwt));
    }

    @Test
    void projectManagerCannotAssignAnotherManager() {
        Jwt jwt = jwt("12", List.of("REQUEST_ASSIGN_SELF"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> JwtAccess.requireProjectManagerAssignment(18L, jwt)
        );

        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
    }

    @Test
    void adminAssignmentPermissionCanAssignAnyVerifiedManager() {
        Jwt jwt = jwt("4", List.of("REQUEST_ASSIGN"));

        assertDoesNotThrow(() -> JwtAccess.requireProjectManagerAssignment(18L, jwt));
    }

    private static Jwt jwt(String subject, List<String> permissions) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject(subject)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("permissions", permissions)
                .build();
    }
}
