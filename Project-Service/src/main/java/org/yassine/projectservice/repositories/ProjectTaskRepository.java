package org.yassine.projectservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.projectservice.entities.ProjectTask;
import org.yassine.projectservice.enums.ProjectTaskStatus;

import java.util.List;
import java.util.Optional;

public interface ProjectTaskRepository extends JpaRepository<ProjectTask, Long> {

    List<ProjectTask> findAllByProject_IdOrderByDueDateAsc(Long projectId);

    List<ProjectTask> findAllByProject_IdAndAssignedTechnicianIdOrderByDueDateAsc(
            Long projectId,
            Long assignedTechnicianId
    );

    Optional<ProjectTask> findByIdAndProject_Id(Long id, Long projectId);

    long countByProject_IdAndStatus(Long projectId, ProjectTaskStatus status);

    long countByProject_Id(Long projectId);

    long countByProject_IdAndStatusIn(Long projectId, List<ProjectTaskStatus> statuses);

    boolean existsByProject_IdAndAssignedTechnicianId(Long projectId, Long technicianId);
}
