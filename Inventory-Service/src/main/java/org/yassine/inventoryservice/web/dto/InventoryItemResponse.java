package org.yassine.inventoryservice.web.dto;

import org.yassine.inventoryservice.entities.InventoryItem;
import org.yassine.inventoryservice.enums.InventoryCategory;
import org.yassine.inventoryservice.enums.InventoryUnit;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventoryItemResponse(
        Long id,
        String sku,
        String name,
        String description,
        InventoryCategory category,
        InventoryUnit unit,
        BigDecimal quantityOnHand,
        BigDecimal quantityReserved,
        BigDecimal quantityAvailable,
        BigDecimal minimumStock,
        boolean lowStock,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static InventoryItemResponse from(InventoryItem item) {
        BigDecimal available = item.getQuantityOnHand().subtract(item.getQuantityReserved());
        return new InventoryItemResponse(
                item.getId(),
                item.getSku(),
                item.getName(),
                item.getDescription(),
                item.getCategory(),
                item.getUnit(),
                item.getQuantityOnHand(),
                item.getQuantityReserved(),
                available,
                item.getMinimumStock(),
                available.compareTo(item.getMinimumStock()) <= 0,
                item.isActive(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
