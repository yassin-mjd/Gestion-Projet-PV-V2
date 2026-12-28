package org.yassine.projectservice.web.dto;

import jakarta.validation.constraints.NotNull;
import org.yassine.projectservice.enums.ProjectStatus;

public record ChangeProjectStatusRequest(
        @NotNull ProjectStatus status
) {
}
