package org.yassine.projectservice.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CommercialPaymentTermDetails(
        Long id,
        String trigger,
        BigDecimal percentage,
        BigDecimal amount,
        String status
) {
}
