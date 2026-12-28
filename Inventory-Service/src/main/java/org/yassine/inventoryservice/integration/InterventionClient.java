package org.yassine.inventoryservice.integration;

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
public class InterventionClient {

    private final RestClient restClient;

    public InterventionClient(
            RestClient.Builder restClientBuilder,
            @Value("${services.intervention.base-url}") String baseUrl
    ) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public InterventionDetails verifyReservationTarget(
            Long interventionId,
            Long requestedTechnicianId,
            Long actorId,
            boolean admin,
            String accessToken
    ) {
        InterventionDetails intervention = findById(interventionId, accessToken);
        if (!interventionId.equals(intervention.id())
                || intervention.projectManagerId() == null
                || intervention.assignedTechnicianId() == null
                || intervention.status() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Intervention-Service a retourné des données d'affectation incomplètes."
            );
        }
        if (!admin && !actorId.equals(intervention.projectManagerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette intervention est gérée par un autre chef de projet."
            );
        }
        if (requestedTechnicianId != null
                && !requestedTechnicianId.equals(intervention.assignedTechnicianId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le technicien demandé n'est pas affecté à cette intervention."
            );
        }
        if ("COMPLETED".equals(intervention.status())
                || "CANCELLED".equals(intervention.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le stock ne peut pas être réservé pour une intervention terminée ou annulée."
            );
        }
        return intervention;
    }

    public InterventionDetails verifyMaterialRequestTarget(
            Long interventionId,
            Long technicianId,
            String accessToken
    ) {
        InterventionDetails intervention = findById(interventionId, accessToken);
        if (!interventionId.equals(intervention.id())
                || intervention.projectManagerId() == null
                || intervention.assignedTechnicianId() == null
                || intervention.status() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Intervention-Service a retourné des données d'affectation incomplètes."
            );
        }
        if (!technicianId.equals(intervention.assignedTechnicianId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seul le technicien affecté peut demander du matériel pour cette intervention."
            );
        }
        if ("COMPLETED".equals(intervention.status())
                || "CANCELLED".equals(intervention.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Une demande de matériel ne peut pas être créée pour une intervention terminée ou annulée."
            );
        }
        return intervention;
    }

    private InterventionDetails findById(Long interventionId, String accessToken) {
        try {
            InterventionDetails intervention = restClient.get()
                    .uri("/api/interventions/{id}", interventionId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(InterventionDetails.class);
            if (intervention == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Intervention-Service a retourné une réponse vide."
                );
            }
            return intervention;
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Intervention introuvable.");
        } catch (HttpClientErrorException.Forbidden exception) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas accéder à cette intervention."
            );
        } catch (ResourceAccessException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Intervention-Service est indisponible.");
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Intervention-Service a refusé la vérification de l'intervention."
            );
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La réponse d'Intervention-Service est invalide."
            );
        }
    }
}
