package org.yassine.projectservice.web.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateProjectTaskRequest(
        @NotBlank @Size(max = 160) String title,
        @Size(max = 3000) String description,
        @NotNull @FutureOrPresent LocalDate plannedStartDate,
        @NotNull @FutureOrPresent LocalDate dueDate,
        @Positive Long technicianId
) {
}
