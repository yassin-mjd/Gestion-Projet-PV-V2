package org.yassine.usersservice.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 20) String phoneNumber
) {
}
