package org.yassine.interventionservice.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjectDetails(
        Long id,
        Long clientId,
        Long projectManagerId,
        String status
) {
}
