package org.yassine.projectservice.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Component
public class RequestStatusClient {

    private final RestClient restClient;

    public RequestStatusClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.request.base-url}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public void markConvertedToProject(
            Long requestId,
            Long expectedClientId,
            Long projectManagerId,
            String accessToken
    ) {
        RequestDetails request = findById(requestId, accessToken);
        if (!requestId.equals(request.id())
                || !expectedClientId.equals(request.clientId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Request-Service a retourné une demande ou un client incohérent."
            );
        }
        if (request.assignedProjectManagerId() != null
                && !request.assignedProjectManagerId().equals(projectManagerId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette demande est assignée à un autre chef de projet."
            );
        }

        if ("CONVERTED_TO_PROJECT".equals(request.status())) {
            return;
        }
        if (!"TECHNICAL_STUDY_COMPLETED".equals(request.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La demande doit avoir une étude technique terminée avant sa conversion."
            );
        }

        try {
            restClient.patch()
                    .uri("/api/requests/{id}/status", requestId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("status", "CONVERTED_TO_PROJECT"))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Demande introuvable dans Request-Service."
            );
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Request-Service est indisponible."
            );
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Request-Service a refusé la conversion de la demande."
            );
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La réponse de Request-Service est invalide."
            );
        }
    }

    private RequestDetails findById(Long requestId, String accessToken) {
        try {
            RequestDetails request = restClient.get()
                    .uri("/api/requests/{id}", requestId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(RequestDetails.class);
            if (request == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Request-Service a retourné une réponse vide."
                );
            }
            return request;
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Demande introuvable dans Request-Service."
            );
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Request-Service est indisponible."
            );
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Request-Service a refusé ou n'a pas pu traiter la demande."
            );
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La réponse de Request-Service est invalide."
            );
        }
    }
}
