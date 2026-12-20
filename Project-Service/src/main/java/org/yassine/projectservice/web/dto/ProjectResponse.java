package org.yassine.projectservice.web.dto;

import org.yassine.projectservice.entities.Project;
import org.yassine.projectservice.enums.ProjectStatus;
import org.yassine.projectservice.enums.ProjectType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProjectResponse(
        Long id,
        Long quoteId,
        Long requestId,
        Long clientId,
        Long projectManagerId,
        String name,
        ProjectType projectType,
        BigDecimal budgetAmount,
        String currency,
        ProjectStatus status,
        LocalDate plannedStartDate,
        LocalDate plannedEndDate,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getQuoteId(),
                project.getRequestId(),
                project.getClientId(),
                project.getProjectManagerId(),
                project.getName(),
                project.getProjectType(),
                project.getBudgetAmount(),
                project.getCurrency(),
                project.getStatus(),
                project.getPlannedStartDate(),
                project.getPlannedEndDate(),
                project.getStartedAt(),
                project.getCompletedAt(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
