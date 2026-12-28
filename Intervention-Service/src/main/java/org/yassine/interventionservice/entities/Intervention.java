package org.yassine.interventionservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.yassine.interventionservice.enums.InterventionStatus;
import org.yassine.interventionservice.enums.InterventionType;

import java.time.LocalDateTime;

@Entity
@Table(name = "interventions")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
public class Intervention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long projectId;

    @Column(nullable = false)
    private Long clientId;

    @Column(nullable = false)
    private Long projectManagerId;

    private Long assignedTechnicianId;

    @Column(nullable = false, length = 160)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InterventionType type;

    @Column(length = 3000)
    private String description;

    @Column(nullable = false)
    private LocalDateTime scheduledStartAt;

    @Column(nullable = false)
    private LocalDateTime scheduledEndAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InterventionStatus status = InterventionStatus.PLANNED;

    @Column(length = 4000)
    private String completionReport;

    @Column(length = 2000)
    private String correctionNote;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private Long validatedById;

    private LocalDateTime validatedAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
