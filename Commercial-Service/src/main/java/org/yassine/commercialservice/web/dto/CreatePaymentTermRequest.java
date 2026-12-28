package org.yassine.commercialservice.web.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreatePaymentTermRequest(
        @NotBlank @Size(max = 200) String description,
        @NotNull @Positive BigDecimal amount,
        @FutureOrPresent LocalDate dueDate
) {
}