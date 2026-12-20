package org.yassine.requestservice.web.dto;

import org.yassine.requestservice.entities.CustomerRequest;
import org.yassine.requestservice.enums.InstallationType;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.enums.RequestType;

import java.time.LocalDateTime;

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
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
