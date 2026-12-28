package org.yassine.inventoryservice.web.dto;

import org.yassine.inventoryservice.entities.PurchaseOrderLine;
import org.yassine.inventoryservice.enums.InventoryUnit;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record PurchaseOrderLineResponse(
        Long id,
        Long itemId,
        String sku,
        String itemName,
        InventoryUnit unit,
        BigDecimal orderedQuantity,
        BigDecimal receivedQuantity,
        BigDecimal unitCost,
        BigDecimal lineTotal
) {
    public static PurchaseOrderLineResponse from(PurchaseOrderLine line) {
        return new PurchaseOrderLineResponse(
                line.getId(),
                line.getItem().getId(),
                line.getItem().getSku(),
                line.getItem().getName(),
                line.getItem().getUnit(),
                line.getOrderedQuantity(),
                line.getReceivedQuantity(),
                line.getUnitCost(),
                line.getOrderedQuantity().multiply(line.getUnitCost())
                        .setScale(2, RoundingMode.HALF_UP)
        );
    }
}
