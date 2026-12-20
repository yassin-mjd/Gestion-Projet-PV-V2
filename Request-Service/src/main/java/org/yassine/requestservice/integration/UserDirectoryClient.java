package org.yassine.requestservice.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.requestservice.web.dto.UserRoleResponse;

@Component
public class UserDirectoryClient {

    private final RestClient restClient;

    public UserDirectoryClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.users.base-url}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public boolean isProjectManager(Long userId, String accessToken) {
        try {
            UserRoleResponse response = restClient.get()
                    .uri("/api/users/{id}/role", userId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(UserRoleResponse.class);
            if (response == null || !userId.equals(response.id())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Users-Service a retourné une réponse invalide."
                );
            }
            return response.active() && "PROJECT_MANAGER".equals(response.role());
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Users-Service est indisponible."
            );
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Users-Service n'a pas pu vérifier le rôle du chef de projet."
            );
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La réponse de Users-Service est invalide."
            );
        }
    }
}
