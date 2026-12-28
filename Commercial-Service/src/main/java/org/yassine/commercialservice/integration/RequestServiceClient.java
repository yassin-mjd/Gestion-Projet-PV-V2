package org.yassine.commercialservice.integration;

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
public class RequestServiceClient {

    private final RestClient restClient;

    public RequestServiceClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.request.base-url}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public RequestDetails findById(Long requestId, String accessToken) {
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
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Request-Service a refusé ou n'a pas pu traiter la demande."
            );
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Request-Service est indisponible."
            );
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La réponse de Request-Service est invalide."
            );
        }
    }
}
