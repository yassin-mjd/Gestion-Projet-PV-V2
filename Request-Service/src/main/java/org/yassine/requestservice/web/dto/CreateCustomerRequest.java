package org.yassine.requestservice.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.yassine.requestservice.enums.InstallationType;
import org.yassine.requestservice.enums.RequestType;

public record CreateCustomerRequest(
        @NotNull RequestType requestType,
        InstallationType installationType,
        @NotBlank @Size(max = 100) String city,
        @Size(max = 255) String siteAddress,
        @NotBlank @Size(max = 2000) String description
) {
}