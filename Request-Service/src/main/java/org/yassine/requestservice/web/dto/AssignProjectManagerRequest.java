package org.yassine.requestservice.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AssignProjectManagerRequest(
        @NotNull @Positive Long projectManagerId,
        @Size(max = 1000) String note
) {
}
