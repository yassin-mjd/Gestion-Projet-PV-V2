package org.yassine.projectservice.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CommercialQuoteDetails(
        Long id,
        Long requestId,
        Long clientId,
        String quoteNumber,
        String currency,
        String quoteType,
        BigDecimal totalAmount,
        String status,
        List<CommercialPaymentTermDetails> paymentTerms
) {
}
