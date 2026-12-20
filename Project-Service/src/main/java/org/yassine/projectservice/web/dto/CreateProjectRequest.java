package org.yassine.projectservice.web.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateProjectRequest(
        @NotNull @Positive Long quoteId,
        @NotBlank @Size(max = 160) String name,
        @NotNull @FutureOrPresent LocalDate plannedStartDate,
        @NotNull @FutureOrPresent LocalDate plannedEndDate
) {
}
