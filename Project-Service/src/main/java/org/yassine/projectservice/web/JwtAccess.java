package org.yassine.projectservice.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.projectservice.web.dto.ProjectResponse;

import java.util.List;
import java.util.Objects;

final class JwtAccess {

    private JwtAccess() {
    }

    static boolean hasRole(Jwt jwt, String role) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && roles.contains(role);
    }

    static boolean isAdmin(Jwt jwt) {
        return hasRole(jwt, "ADMIN");
    }

    static boolean isProjectManager(Jwt jwt) {
        return hasRole(jwt, "PROJECT_MANAGER");
    }

    static boolean isClient(Jwt jwt) {
        return hasRole(jwt, "CLIENT");
    }

    static boolean isTechnician(Jwt jwt) {
        return hasRole(jwt, "TECHNICIAN");
    }

    static Long userId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException | NullPointerException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "L'identifiant utilisateur dans le jeton est invalide."
            );
        }
    }

    static void requireProjectAccess(ProjectResponse project, Jwt jwt) {
        if (isAdmin(jwt)) {
            return;
        }
        Long userId = userId(jwt);
        if ((isProjectManager(jwt)
                && Objects.equals(project.projectManagerId(), userId))
                || (hasRole(jwt, "CLIENT")
                && Objects.equals(project.clientId(), userId))) {
            return;
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Vous ne pouvez pas accéder à ce projet."
        );
    }
}
