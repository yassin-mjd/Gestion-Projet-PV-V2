package org.yassine.commercialservice.web.dto;

import org.yassine.commercialservice.entities.Quote;
import org.yassine.commercialservice.enums.QuoteStatus;
import org.yassine.commercialservice.enums.QuoteType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record QuoteResponse(
        Long id,
        Long requestId,
        Long clientId,
        String quoteNumber,
        String currency,
        QuoteType quoteType,
        BigDecimal totalAmount,
        QuoteStatus status,
        LocalDate validUntil,
        List<QuoteLineResponse> lines,
        List<PaymentTermResponse> paymentTerms,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static QuoteResponse from(Quote quote) {
        return new QuoteResponse(
                quote.getId(),
                quote.getRequestId(),
                quote.getClientId(),
                quote.getQuoteNumber(),
                quote.getCurrency(),
                quote.getQuoteType(),
                quote.getTotalAmount(),
                quote.getStatus(),
                quote.getValidUntil(),
                quote.getLines().stream()
                        .map(QuoteLineResponse::from)
                        .toList(),
                quote.getPaymentTerms().stream()
                        .map(PaymentTermResponse::from)
                        .toList(),
                quote.getCreatedAt(),
                quote.getUpdatedAt()
        );
    }
}
