package org.yassine.projectservice.web.dto;

import org.yassine.projectservice.entities.ProjectTask;
import org.yassine.projectservice.enums.ProjectTaskStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProjectTaskResponse(
        Long id,
        Long projectId,
        String title,
        String description,
        Long assignedTechnicianId,
        LocalDate plannedStartDate,
        LocalDate dueDate,
        ProjectTaskStatus status,
        LocalDateTime completedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProjectTaskResponse from(ProjectTask task) {
        return new ProjectTaskResponse(
                task.getId(),
                task.getProject().getId(),
                task.getTitle(),
                task.getDescription(),
                task.getAssignedTechnicianId(),
                task.getPlannedStartDate(),
                task.getDueDate(),
                task.getStatus(),
                task.getCompletedAt(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }
}
