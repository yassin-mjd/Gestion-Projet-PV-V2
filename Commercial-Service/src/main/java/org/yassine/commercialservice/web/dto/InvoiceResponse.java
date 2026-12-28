package org.yassine.commercialservice.web.dto;

import org.yassine.commercialservice.entities.Invoice;
import org.yassine.commercialservice.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InvoiceResponse(
        Long id,
        String invoiceNumber,
        Long paymentId,
        Long quoteId,
        Long clientId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        String transactionReference,
        LocalDateTime paidAt,
        LocalDateTime issuedAt
) {
    public static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getPayment().getId(),
                invoice.getQuoteId(),
                invoice.getClientId(),
                invoice.getAmount(),
                invoice.getCurrency(),
                invoice.getPaymentMethod(),
                invoice.getTransactionReference(),
                invoice.getPaidAt(),
                invoice.getIssuedAt()
        );
    }
}
