package org.yassine.commercialservice.integration;

public record RequestDetails(
        Long id,
        Long clientId,
        String requestType,
        String status
) {
}
