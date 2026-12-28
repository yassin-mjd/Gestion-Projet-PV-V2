package org.yassine.inventoryservice.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSupplierRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 150) String contactName,
        @Email @Size(max = 180) String email,
        @Size(max = 30) String phoneNumber,
        @Size(max = 500) String address
) {
}
