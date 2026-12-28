package org.yassine.inventoryservice.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ReservationLineRequest(
        @NotNull @Positive Long itemId,
        @NotNull @DecimalMin("0.001") @Digits(integer = 11, fraction = 3)
        BigDecimal quantity
) {
}
