package org.yassine.interventionservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.yassine.interventionservice.entities.Intervention;
import org.yassine.interventionservice.enums.InterventionStatus;

import java.util.List;

public interface InterventionRepository extends JpaRepository<Intervention, Long> {

    List<Intervention> findAllByOrderByScheduledStartAtAsc();

    List<Intervention> findAllByProjectIdOrderByScheduledStartAtAsc(Long projectId);

    List<Intervention> findAllByProjectManagerIdOrderByScheduledStartAtAsc(Long projectManagerId);

    List<Intervention> findAllByAssignedTechnicianIdOrderByScheduledStartAtAsc(Long technicianId);

    @Query("""
            select case when count(intervention) > 0 then true else false end
            from Intervention intervention
            where intervention.assignedTechnicianId = :technicianId
              and intervention.status in :blockingStatuses
              and (:excludedInterventionId is null or intervention.id <> :excludedInterventionId)
              and intervention.scheduledStartAt < :scheduledEndAt
              and intervention.scheduledEndAt > :scheduledStartAt
            """)
    boolean existsScheduleConflict(
            @Param("technicianId") Long technicianId,
            @Param("blockingStatuses") List<InterventionStatus> blockingStatuses,
            @Param("excludedInterventionId") Long excludedInterventionId,
            @Param("scheduledStartAt") java.time.LocalDateTime scheduledStartAt,
            @Param("scheduledEndAt") java.time.LocalDateTime scheduledEndAt
    );
}
