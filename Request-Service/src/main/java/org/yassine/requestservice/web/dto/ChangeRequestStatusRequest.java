package org.yassine.requestservice.web.dto;

import jakarta.validation.constraints.NotNull;
import org.yassine.requestservice.enums.RequestStatus;

public record ChangeRequestStatusRequest(
        @NotNull RequestStatus status
) {
}
