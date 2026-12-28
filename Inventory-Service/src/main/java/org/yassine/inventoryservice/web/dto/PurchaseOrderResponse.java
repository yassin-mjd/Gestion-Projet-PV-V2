package org.yassine.inventoryservice.web.dto;

import org.yassine.inventoryservice.entities.PurchaseOrder;
import org.yassine.inventoryservice.enums.PurchaseOrderStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

public record PurchaseOrderResponse(
        Long id,
        String orderNumber,
        Long supplierId,
        String supplierName,
        Long createdById,
        PurchaseOrderStatus status,
        String notes,
        LocalDateTime orderedAt,
        List<PurchaseOrderLineResponse> lines,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static PurchaseOrderResponse from(PurchaseOrder purchaseOrder) {
        List<PurchaseOrderLineResponse> lines = purchaseOrder.getLines()
                .stream()
                .map(PurchaseOrderLineResponse::from)
                .toList();
        BigDecimal total = lines.stream()
                .map(PurchaseOrderLineResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new PurchaseOrderResponse(
                purchaseOrder.getId(),
                purchaseOrder.getOrderNumber(),
                purchaseOrder.getSupplier().getId(),
                purchaseOrder.getSupplier().getName(),
                purchaseOrder.getCreatedById(),
                purchaseOrder.getStatus(),
                purchaseOrder.getNotes(),
                purchaseOrder.getOrderedAt(),
                lines,
                total,
                purchaseOrder.getCreatedAt(),
                purchaseOrder.getUpdatedAt()
        );
    }
}
