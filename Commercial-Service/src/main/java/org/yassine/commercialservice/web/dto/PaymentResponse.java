package org.yassine.commercialservice.web.dto;

import org.yassine.commercialservice.entities.Payment;
import org.yassine.commercialservice.enums.PaymentMethod;
import org.yassine.commercialservice.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        Long id,
        Long paymentTermId,
        BigDecimal amount,
        PaymentMethod method,
        PaymentStatus status,
        String transactionReference,
        LocalDateTime paidAt
) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getPaymentTerm().getId(),
                payment.getAmount(),
                payment.getMethod(),
                payment.getStatus(),
                payment.getTransactionReference(),
                payment.getPaidAt()
        );
    }
}
