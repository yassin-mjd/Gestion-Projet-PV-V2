package org.yassine.inventoryservice.web.dto;

import org.yassine.inventoryservice.entities.InventoryReservationLine;
import org.yassine.inventoryservice.enums.InventoryUnit;

import java.math.BigDecimal;

public record ReservationLineResponse(
        Long itemId,
        String sku,
        String itemName,
        InventoryUnit unit,
        BigDecimal quantity
) {
    public static ReservationLineResponse from(InventoryReservationLine line) {
        return new ReservationLineResponse(
                line.getItem().getId(),
                line.getItem().getSku(),
                line.getItem().getName(),
                line.getItem().getUnit(),
                line.getQuantity()
        );
    }
}
