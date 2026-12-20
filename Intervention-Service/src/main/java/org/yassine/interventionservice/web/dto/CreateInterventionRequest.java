package org.yassine.interventionservice.web.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.yassine.interventionservice.enums.InterventionType;

import java.time.LocalDateTime;

public record CreateInterventionRequest(
        @NotNull @Positive Long projectId,
        @NotBlank @Size(max = 160) String title,
        @NotNull InterventionType type,
        @Size(max = 3000) String description,
        @NotNull @FutureOrPresent LocalDateTime scheduledStartAt,
        @NotNull @FutureOrPresent LocalDateTime scheduledEndAt,
        @Positive Long technicianId
) {
}
