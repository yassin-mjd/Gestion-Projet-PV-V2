package org.yassine.projectservice.web.dto;

import jakarta.validation.constraints.NotNull;
import org.yassine.projectservice.enums.ProjectTaskStatus;

public record ChangeProjectTaskStatusRequest(@NotNull ProjectTaskStatus status) {
}
