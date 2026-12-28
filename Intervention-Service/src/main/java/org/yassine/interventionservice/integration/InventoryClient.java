package org.yassine.interventionservice.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.inventory.base-url}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public void consumeReservations(Long interventionId, String accessToken) {
        for (InventoryReservationDetails reservation : findReservations(interventionId, accessToken)) {
            if ("RESERVED".equals(reservation.status())) {
                postReservationAction(reservation.id(), "consume", accessToken);
            }
        }
    }

    public void releaseReservations(Long interventionId, String accessToken) {
        for (InventoryReservationDetails reservation : findReservations(interventionId, accessToken)) {
            if ("RESERVED".equals(reservation.status())) {
                postReservationAction(reservation.id(), "release", accessToken);
            }
        }
    }

    private List<InventoryReservationDetails> findReservations(
            Long interventionId,
            String accessToken
    ) {
        try {
            List<InventoryReservationDetails> reservations = restClient.get()
                    .uri("/api/inventory/interventions/{id}/reservations", interventionId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return reservations == null ? List.of() : reservations;
        } catch (HttpClientErrorException.Forbidden exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Inventory-Service a refusé l'accès aux réservations.");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Inventory-Service est indisponible.");
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Inventory-Service a refusé la consultation des réservations.");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La réponse d'Inventory-Service est invalide.");
        }
    }

    private void postReservationAction(Long reservationId, String action, String accessToken) {
        try {
            restClient.post()
                    .uri("/api/inventory/reservations/{id}/{action}", reservationId, action)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable dans Inventory-Service.");
        } catch (HttpClientErrorException.Forbidden exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Inventory-Service a refusé la réservation.");
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Inventory-Service est indisponible.");
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Inventory-Service a refusé la mise à jour de la réservation.");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La réponse d'Inventory-Service est invalide.");
        }
    }
}
