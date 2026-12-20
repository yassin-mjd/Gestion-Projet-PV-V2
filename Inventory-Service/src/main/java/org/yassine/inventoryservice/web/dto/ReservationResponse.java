package org.yassine.inventoryservice.web.dto;

import org.yassine.inventoryservice.entities.InventoryReservation;
import org.yassine.inventoryservice.enums.ReservationStatus;

import java.time.LocalDateTime;
import java.util.List;

public record ReservationResponse(
        Long id,
        Long interventionId,
        Long createdById,
        Long technicianId,
        ReservationStatus status,
        List<ReservationLineResponse> lines,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static ReservationResponse from(InventoryReservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getInterventionId(),
                reservation.getCreatedById(),
                reservation.getTechnicianId(),
                reservation.getStatus(),
                reservation.getLines().stream().map(ReservationLineResponse::from).toList(),
                reservation.getCreatedAt(),
                reservation.getUpdatedAt()
        );
    }
}
