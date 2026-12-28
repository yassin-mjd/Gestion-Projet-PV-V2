package org.yassine.inventoryservice.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.yassine.inventoryservice.enums.InventoryCategory;
import org.yassine.inventoryservice.enums.InventoryUnit;

import java.math.BigDecimal;

public record UpdateInventoryItemRequest(
        @NotBlank @Size(max = 60) @Pattern(regexp = "[A-Za-z0-9._-]+") String sku,
        @NotBlank @Size(max = 160) String name,
        @Size(max = 1000) String description,
        @NotNull InventoryCategory category,
        @NotNull InventoryUnit unit,
        @NotNull @DecimalMin("0.000") @Digits(integer = 11, fraction = 3)
        BigDecimal minimumStock,
        boolean active
) {
}
