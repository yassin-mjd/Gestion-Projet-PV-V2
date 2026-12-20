package org.yassine.commercialservice.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateQuoteRequest(
        @NotNull @Positive Long requestId,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
        @NotNull @FutureOrPresent LocalDate validUntil,
        @NotEmpty List<@Valid CreateQuoteLineRequest> lines,
        @Size(max = 12) List<@Valid CreatePaymentTermRequest> maintenancePaymentTerms
) {
}
