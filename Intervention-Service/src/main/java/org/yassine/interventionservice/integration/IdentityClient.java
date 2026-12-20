package org.yassine.interventionservice.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class IdentityClient {

    private final RestClient restClient;

    public IdentityClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.identity.base-url}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public void requireTechnician(Long userId, String accessToken) {
        UserRoleDetails user = findRole(userId, accessToken);
        if (!userId.equals(user.id())) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Users-Service a retourné un utilisateur incohérent.");
        }
        if (!"TECHNICIAN".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'utilisateur affecté doit avoir le rôle TECHNICIAN.");
        }
    }

    private UserRoleDetails findRole(Long userId, String accessToken) {
        try {
            UserRoleDetails user = restClient.get()
                    .uri("/api/users/{id}/role", userId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(UserRoleDetails.class);
            if (user == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Users-Service a retourné une réponse vide.");
            }
            return user;
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Technicien introuvable dans Users-Service.");
        } catch (HttpClientErrorException.Forbidden exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Users-Service a refusé la vérification du technicien.");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Users-Service est indisponible.");
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Users-Service a refusé la vérification du technicien.");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La réponse de Users-Service est invalide.");
        }
    }
}
