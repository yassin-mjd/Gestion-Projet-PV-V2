package org.yassine.interventionservice.web.dto;

import org.yassine.interventionservice.entities.Intervention;
import org.yassine.interventionservice.enums.InterventionStatus;
import org.yassine.interventionservice.enums.InterventionType;

import java.time.LocalDateTime;

public record InterventionResponse(
        Long id,
        Long projectId,
        Long clientId,
        Long projectManagerId,
        Long assignedTechnicianId,
        String title,
        InterventionType type,
        String description,
        LocalDateTime scheduledStartAt,
        LocalDateTime scheduledEndAt,
        InterventionStatus status,
        String completionReport,
        String correctionNote,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        Long validatedById,
        LocalDateTime validatedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static InterventionResponse from(Intervention intervention) {
        return new InterventionResponse(
                intervention.getId(),
                intervention.getProjectId(),
                intervention.getClientId(),
                intervention.getProjectManagerId(),
                intervention.getAssignedTechnicianId(),
                intervention.getTitle(),
                intervention.getType(),
                intervention.getDescription(),
                intervention.getScheduledStartAt(),
                intervention.getScheduledEndAt(),
                intervention.getStatus(),
                intervention.getCompletionReport(),
                intervention.getCorrectionNote(),
                intervention.getStartedAt(),
                intervention.getCompletedAt(),
                intervention.getValidatedById(),
                intervention.getValidatedAt(),
                intervention.getCreatedAt(),
                intervention.getUpdatedAt()
        );
    }
}
