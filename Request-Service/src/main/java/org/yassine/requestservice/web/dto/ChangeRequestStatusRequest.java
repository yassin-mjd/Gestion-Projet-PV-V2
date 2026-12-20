package org.yassine.requestservice.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.yassine.requestservice.enums.RequestStatus;

public record ChangeRequestStatusRequest(
        @NotNull RequestStatus status,
        @Size(max = 1000) String note
) {
}
