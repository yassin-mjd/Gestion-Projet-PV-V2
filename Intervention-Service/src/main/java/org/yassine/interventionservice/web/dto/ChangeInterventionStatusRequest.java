package org.yassine.interventionservice.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.yassine.interventionservice.enums.InterventionStatus;

public record ChangeInterventionStatusRequest(
        @NotNull InterventionStatus status,
        @Size(max = 4000) String completionReport,
        @Size(max = 2000) String correctionNote
) {
}
