package org.yassine.requestservice.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import org.yassine.requestservice.web.dto.CustomerRequestResponse;

final class JwtAccess {

    private JwtAccess() {
    }

    static boolean isStaff(Jwt jwt) {
        return isAdmin(jwt) || isProjectManager(jwt);
    }

    static boolean isAdmin(Jwt jwt) {
        return hasRole(jwt, "ADMIN");
    }

    static boolean isProjectManager(Jwt jwt) {
        return hasRole(jwt, "PROJECT_MANAGER");
    }

    private static boolean hasRole(Jwt jwt, String role) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        return roles != null && roles.contains(role);
    }

    static void requireClientOwnership(Long ownerClientId, Jwt jwt) {
        if (!isStaff(jwt) && !Objects.equals(ownerClientId, userId(jwt))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas accéder à cette demande."
            );
        }
    }

    static void requireProjectManagerAssignment(Long projectManagerId, Jwt jwt) {
        if (hasPermission(jwt, "REQUEST_ASSIGN")) {
            return;
        }
        if (hasPermission(jwt, "REQUEST_ASSIGN_SELF")
                && Objects.equals(projectManagerId, userId(jwt))) {
            return;
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Un chef de projet ne peut s'affecter qu'une demande à lui-même."
        );
    }

    private static boolean hasPermission(Jwt jwt, String permission) {
        List<String> permissions = jwt.getClaimAsStringList("permissions");
        return permissions != null && permissions.contains(permission);
    }

    static void requireRequestAccess(CustomerRequestResponse request, Jwt jwt) {
        if (isAdmin(jwt)) {
            return;
        }
        if (isProjectManager(jwt)) {
            boolean submittedAndAvailable = request.status()
                    == org.yassine.requestservice.enums.RequestStatus.SUBMITTED;
            boolean assignedToCurrentManager = Objects.equals(
                    request.assignedProjectManagerId(),
                    userId(jwt)
            );
            if (submittedAndAvailable || assignedToCurrentManager) {
                return;
            }
        } else if (Objects.equals(request.clientId(), userId(jwt))) {
            return;
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Vous ne pouvez pas accéder à cette demande."
        );
    }

    static Long userId(Jwt jwt) {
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
