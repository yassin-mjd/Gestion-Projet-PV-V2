package org.yassine.commercialservice.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateQuoteRequest(
        @NotBlank @Size(min = 3, max = 3) String currency,
        @FutureOrPresent LocalDate validUntil,
        @NotEmpty List<@Valid CreateQuoteLineRequest> lines,
        @Size(max = 12) List<@Valid CreatePaymentTermRequest> maintenancePaymentTerms
) {
}