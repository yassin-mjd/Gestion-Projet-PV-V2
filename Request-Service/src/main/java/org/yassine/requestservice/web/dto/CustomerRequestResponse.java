package org.yassine.requestservice.web.dto;

import org.yassine.requestservice.entities.CustomerRequest;
import org.yassine.requestservice.enums.InstallationType;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.enums.RequestType;

import java.time.LocalDateTime;
import java.math.BigDecimal;

public record CustomerRequestResponse(
        Long id,
        Long clientId,
        Long assignedProjectManagerId,
        RequestType requestType,
        InstallationType installationType,
        String city,
        String siteAddress,
        String description,
        RequestStatus status,
        String technicalStudyNotes,
        BigDecimal estimatedCapacityKw,
        BigDecimal estimatedBudget,
        BigDecimal availableRoofAreaSqm,
        BigDecimal monthlyConsumptionKwh,
        BigDecimal requestedBatteryCapacityKwh,
        Boolean gridConnectionAvailable,
        String technicalConstraints,
        LocalDateTime technicalStudyCompletedAt,
        LocalDateTime siteVisitScheduledAt,
        String siteVisitAddress,
        String siteVisitNotes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static CustomerRequestResponse from(CustomerRequest request) {
        return new CustomerRequestResponse(
                request.getId(),
                request.getClientId(),
                request.getAssignedProjectManagerId(),
                request.getRequestType(),
                request.getInstallationType(),
                request.getCity(),
                request.getSiteAddress(),
                request.getDescription(),
                request.getStatus(),
                request.getTechnicalStudyNotes(),
                request.getEstimatedCapacityKw(),
                request.getEstimatedBudget(),
                request.getAvailableRoofAreaSqm(),
                request.getMonthlyConsumptionKwh(),
                request.getRequestedBatteryCapacityKwh(),
                request.getGridConnectionAvailable(),
                request.getTechnicalConstraints(),
                request.getTechnicalStudyCompletedAt(),
                request.getSiteVisitScheduledAt(),
                request.getSiteVisitAddress(),
                request.getSiteVisitNotes(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
