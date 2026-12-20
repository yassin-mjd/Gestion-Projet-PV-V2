package org.yassine.requestservice.entities;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.yassine.requestservice.enums.InstallationType;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.enums.RequestType;

import java.time.LocalDateTime;
import java.math.BigDecimal;

import static jakarta.persistence.GenerationType.IDENTITY;
import static lombok.AccessLevel.PROTECTED;
import static lombok.AccessLevel.PUBLIC;

@Entity @Builder
@Table(name = "customer_requests") @EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor(access = PUBLIC) @AllArgsConstructor
public class CustomerRequest {
    @Id
    @GeneratedValue(strategy = IDENTITY)
        private Long id;
    @Column(nullable = false)
        private Long clientId;
        private Long assignedProjectManagerId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
        private RequestType requestType;
    @Enumerated(EnumType.STRING)
        private InstallationType installationType;
    @Column(nullable = false, length = 100)
        private String city;
    @Column(length = 255)
        private String siteAddress;
    @Column(nullable = false, length = 2000)
        private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
        private RequestStatus status = RequestStatus.SUBMITTED;
    @Column(length = 4000)
        private String technicalStudyNotes;
    @Column(precision = 10, scale = 2)
        private BigDecimal estimatedCapacityKw;
    @Column(precision = 14, scale = 2)
        private BigDecimal estimatedBudget;
    @Column(precision = 12, scale = 2)
        private BigDecimal availableRoofAreaSqm;
    @Column(precision = 12, scale = 2)
        private BigDecimal monthlyConsumptionKwh;
    @Column(precision = 12, scale = 2)
        private BigDecimal requestedBatteryCapacityKwh;
        private Boolean gridConnectionAvailable;
    @Column(length = 2000)
        private String technicalConstraints;
        private LocalDateTime technicalStudyCompletedAt;
        private LocalDateTime siteVisitScheduledAt;
    @Column(length = 255)
        private String siteVisitAddress;
    @Column(length = 2000)
        private String siteVisitNotes;
    @CreatedDate
    @Column(nullable = false, updatable = false)
        private LocalDateTime createdAt;
    @LastModifiedDate
    @Column(nullable = false)
        private LocalDateTime updatedAt;
}
