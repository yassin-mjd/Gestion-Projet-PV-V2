package org.yassine.inventoryservice.web.dto;

import org.yassine.inventoryservice.entities.MaterialRequest;
import org.yassine.inventoryservice.enums.MaterialRequestStatus;

import java.time.LocalDateTime;
import java.util.List;

public record MaterialRequestResponse(
        Long id,
        Long interventionId,
        Long technicianId,
        Long projectManagerId,
        Long requestedById,
        MaterialRequestStatus status,
        String requestNote,
        String decisionNote,
        Long reviewedById,
        LocalDateTime reviewedAt,
        Long reservationId,
        List<MaterialRequestLineResponse> lines,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static MaterialRequestResponse from(MaterialRequest request) {
        return new MaterialRequestResponse(
                request.getId(),
                request.getInterventionId(),
                request.getTechnicianId(),
                request.getProjectManagerId(),
                request.getRequestedById(),
                request.getStatus(),
                request.getRequestNote(),
                request.getDecisionNote(),
                request.getReviewedById(),
                request.getReviewedAt(),
                request.getReservationId(),
                request.getLines().stream().map(MaterialRequestLineResponse::from).toList(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
