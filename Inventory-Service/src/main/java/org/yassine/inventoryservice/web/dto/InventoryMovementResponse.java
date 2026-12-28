package org.yassine.inventoryservice.web.dto;

import org.yassine.inventoryservice.entities.InventoryMovement;
import org.yassine.inventoryservice.enums.MovementType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventoryMovementResponse(
        Long id,
        Long itemId,
        String sku,
        MovementType type,
        BigDecimal quantity,
        String referenceType,
        Long referenceId,
        Long performedById,
        String note,
        LocalDateTime createdAt
) {
    public static InventoryMovementResponse from(InventoryMovement movement) {
        return new InventoryMovementResponse(
                movement.getId(),
                movement.getItem().getId(),
                movement.getItem().getSku(),
                movement.getType(),
                movement.getQuantity(),
                movement.getReferenceType(),
                movement.getReferenceId(),
                movement.getPerformedById(),
                movement.getNote(),
                movement.getCreatedAt()
        );
    }
}
