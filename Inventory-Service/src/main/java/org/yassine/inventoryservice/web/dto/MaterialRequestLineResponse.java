package org.yassine.inventoryservice.web.dto;

import org.yassine.inventoryservice.entities.MaterialRequestLine;
import org.yassine.inventoryservice.enums.InventoryUnit;

import java.math.BigDecimal;

public record MaterialRequestLineResponse(
        Long itemId,
        String sku,
        String itemName,
        InventoryUnit unit,
        BigDecimal quantity
) {
    public static MaterialRequestLineResponse from(MaterialRequestLine line) {
        return new MaterialRequestLineResponse(
                line.getItem().getId(),
                line.getItem().getSku(),
                line.getItem().getName(),
                line.getItem().getUnit(),
                line.getQuantity()
        );
    }
}
