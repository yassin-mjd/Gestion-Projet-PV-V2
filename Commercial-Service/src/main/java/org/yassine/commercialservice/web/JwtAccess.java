package org.yassine.commercialservice.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

final class JwtAccess {

    private JwtAccess() {
    }

    static boolean isStaff(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null
                && (roles.contains("ADMIN") || roles.contains("PROJECT_MANAGER"));
    }

    static Long clientIdFor(Jwt jwt) {
        return isStaff(jwt) ? null : userId(jwt);
    }

    static void requireClientOwnership(Long ownerClientId, Jwt jwt) {
        if (!isStaff(jwt) && !Objects.equals(ownerClientId, userId(jwt))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas accéder à cette ressource."
            );
        }
    }

    private static Long userId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException | NullPointerException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "L'identifiant du client dans le jeton est invalide."
            );
        }
    }
}
