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
public class ProjectClient {

    private final RestClient restClient;

    public ProjectClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.project.base-url}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public ProjectDetails findById(Long projectId, String accessToken) {
        try {
            ProjectDetails project = restClient.get()
                    .uri("/api/projects/{id}", projectId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(ProjectDetails.class);
            if (project == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Project-Service a retourné une réponse vide.");
            }
            return project;
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable.");
        } catch (HttpClientErrorException.Forbidden exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez pas accéder à ce projet.");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Project-Service est indisponible.");
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Project-Service a refusé la vérification du projet.");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La réponse de Project-Service est invalide.");
        }
    }
}
