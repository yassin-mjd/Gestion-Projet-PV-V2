package org.yassine.projectservice.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RequestDetails(
        Long id,
        Long clientId,
        Long assignedProjectManagerId,
        String status
) {
}
