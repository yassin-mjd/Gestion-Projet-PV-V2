package org.yassine.inventoryservice.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record CreateReservationRequest(
        @NotNull @Positive Long interventionId,
        @Positive Long technicianId,
        @NotEmpty List<@Valid ReservationLineRequest> lines
) {
}
