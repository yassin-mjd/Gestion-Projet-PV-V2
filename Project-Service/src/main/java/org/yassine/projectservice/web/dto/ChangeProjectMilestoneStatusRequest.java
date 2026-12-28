package org.yassine.projectservice.web.dto;

import jakarta.validation.constraints.NotNull;
import org.yassine.projectservice.enums.ProjectMilestoneStatus;

public record ChangeProjectMilestoneStatusRequest(@NotNull ProjectMilestoneStatus status) {
}
