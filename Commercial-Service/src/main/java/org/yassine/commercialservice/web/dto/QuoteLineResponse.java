package org.yassine.commercialservice.web.dto;

import org.yassine.commercialservice.entities.QuoteLine;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record QuoteLineResponse(
        Long id,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
    public static QuoteLineResponse from(QuoteLine line) {
        BigDecimal lineTotal = line.getQuantity()
                .multiply(line.getUnitPrice())
                .setScale(2, RoundingMode.HALF_UP);

        return new QuoteLineResponse(
                line.getId(),
                line.getDescription(),
                line.getQuantity(),
                line.getUnitPrice(),
                lineTotal
        );
    }
}