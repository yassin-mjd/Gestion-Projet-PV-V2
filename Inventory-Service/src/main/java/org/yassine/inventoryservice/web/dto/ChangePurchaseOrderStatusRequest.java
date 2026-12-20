package org.yassine.inventoryservice.web.dto;

import jakarta.validation.constraints.NotNull;
import org.yassine.inventoryservice.enums.PurchaseOrderStatus;

public record ChangePurchaseOrderStatusRequest(@NotNull PurchaseOrderStatus status) {
}
