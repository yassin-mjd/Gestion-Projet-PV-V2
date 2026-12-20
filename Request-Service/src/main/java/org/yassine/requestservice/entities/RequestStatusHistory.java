package org.yassine.requestservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.yassine.requestservice.enums.RequestStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "request_status_history")
@Getter
@Setter
@NoArgsConstructor
public class RequestStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long requestId;

    @Enumerated(EnumType.STRING)
    private RequestStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(nullable = false)
    private Long actorId;

    @Column(length = 1000)
    private String note;

    @Column(nullable = false, updatable = false)
    private LocalDateTime changedAt;

    public RequestStatusHistory(
            Long requestId,
            RequestStatus previousStatus,
            RequestStatus status,
            Long actorId,
            String note
    ) {
        this.requestId = requestId;
        this.previousStatus = previousStatus;
        this.status = status;
        this.actorId = actorId;
        this.note = note;
        this.changedAt = LocalDateTime.now();
    }
}
