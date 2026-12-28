package org.yassine.requestservice.web.dto;

import org.yassine.requestservice.entities.RequestStatusHistory;
import org.yassine.requestservice.enums.RequestStatus;

import java.time.LocalDateTime;

public record RequestStatusHistoryResponse(
        Long id,
        Long requestId,
        RequestStatus previousStatus,
        RequestStatus status,
        Long actorId,
        String note,
        LocalDateTime changedAt
) {
    public static RequestStatusHistoryResponse from(RequestStatusHistory history) {
        return new RequestStatusHistoryResponse(
                history.getId(),
                history.getRequestId(),
                history.getPreviousStatus(),
                history.getStatus(),
                history.getActorId(),
                history.getNote(),
                history.getChangedAt()
        );
    }
}
