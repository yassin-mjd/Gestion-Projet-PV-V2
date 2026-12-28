package org.yassine.commercialservice.web.dto;

import org.yassine.commercialservice.entities.PaymentTerm;
import org.yassine.commercialservice.enums.PaymentTermStatus;
import org.yassine.commercialservice.enums.PaymentTrigger;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentTermResponse(
        Long id,
        PaymentTrigger trigger,
        String description,
        BigDecimal percentage,
        BigDecimal amount,
        LocalDate dueDate,
        PaymentTermStatus status
) {
    public static PaymentTermResponse from(PaymentTerm term) {
        return new PaymentTermResponse(
                term.getId(),
                term.getTrigger(),
                term.getDescription(),
                term.getPercentage(),
                term.getAmount(),
                term.getDueDate(),
                term.getStatus()
        );
    }
}