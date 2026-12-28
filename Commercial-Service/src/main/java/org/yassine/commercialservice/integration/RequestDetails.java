package org.yassine.commercialservice.integration;

public record RequestDetails(
        Long id,
        Long clientId,
        Long assignedProjectManagerId,
        String requestType,
        String status
) {
}
