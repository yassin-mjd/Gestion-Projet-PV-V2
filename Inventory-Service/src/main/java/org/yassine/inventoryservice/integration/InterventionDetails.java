package org.yassine.inventoryservice.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InterventionDetails(
        Long id,
        Long projectManagerId,
        Long assignedTechnicianId,
        String status
) {
}
