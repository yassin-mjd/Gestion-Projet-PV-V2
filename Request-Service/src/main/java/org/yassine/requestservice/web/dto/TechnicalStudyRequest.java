package org.yassine.requestservice.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TechnicalStudyRequest(
        @NotBlank @Size(max = 4000) String notes,
        @NotNull @DecimalMin("0.01") BigDecimal estimatedCapacityKw,
        @NotNull @DecimalMin("0.00") BigDecimal estimatedBudget
) {
}
