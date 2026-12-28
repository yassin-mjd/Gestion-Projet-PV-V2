package org.yassine.projectservice.web.dto;

import org.yassine.projectservice.entities.ProjectMilestone;
import org.yassine.projectservice.enums.ProjectMilestoneStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProjectMilestoneResponse(
        Long id,
        Long projectId,
        String title,
        String description,
        LocalDate targetDate,
        ProjectMilestoneStatus status,
        LocalDateTime achievedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProjectMilestoneResponse from(ProjectMilestone milestone) {
        return new ProjectMilestoneResponse(
                milestone.getId(),
                milestone.getProject().getId(),
                milestone.getTitle(),
                milestone.getDescription(),
                milestone.getTargetDate(),
                milestone.getStatus(),
                milestone.getAchievedAt(),
                milestone.getCreatedAt(),
                milestone.getUpdatedAt()
        );
    }
}
