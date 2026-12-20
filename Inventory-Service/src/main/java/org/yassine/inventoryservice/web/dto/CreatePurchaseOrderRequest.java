package org.yassine.inventoryservice.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreatePurchaseOrderRequest(
        @NotNull @Positive Long supplierId,
        @NotEmpty List<@Valid PurchaseOrderLineRequest> lines,
        @Size(max = 2000) String notes
) {
}
