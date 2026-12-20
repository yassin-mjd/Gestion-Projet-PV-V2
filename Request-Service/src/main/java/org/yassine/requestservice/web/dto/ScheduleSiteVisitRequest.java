package org.yassine.requestservice.web.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ScheduleSiteVisitRequest(
        @NotNull @Future LocalDateTime scheduledAt,
        @NotBlank @Size(max = 255) String address,
        @Size(max = 2000) String notes
) {
}
