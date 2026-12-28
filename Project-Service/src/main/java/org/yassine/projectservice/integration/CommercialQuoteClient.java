package org.yassine.projectservice.integration;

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
public class CommercialQuoteClient {

    private final RestClient restClient;

    public CommercialQuoteClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.commercial.base-url}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public CommercialQuoteDetails findById(Long quoteId, String accessToken) {
        try {
            CommercialQuoteDetails quote = restClient.get()
                    .uri("/api/quotes/{id}", quoteId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(CommercialQuoteDetails.class);

            if (quote == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Commercial-Service a retourné une réponse vide."
                );
            }
            return quote;
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Devis introuvable dans Commercial-Service."
            );
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Commercial-Service est indisponible."
            );
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Commercial-Service a refusé ou n'a pas pu traiter la demande."
            );
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La réponse de Commercial-Service est invalide."
            );
        }
    }
}
