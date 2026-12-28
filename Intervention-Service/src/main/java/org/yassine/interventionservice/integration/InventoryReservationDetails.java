package org.yassine.interventionservice.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InventoryReservationDetails(
        Long id,
        String status
) {
}
