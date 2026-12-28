package org.yassine.projectservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.projectservice.entities.ProjectMilestone;
import org.yassine.projectservice.enums.ProjectMilestoneStatus;

import java.util.List;
import java.util.Optional;

public interface ProjectMilestoneRepository extends JpaRepository<ProjectMilestone, Long> {

    List<ProjectMilestone> findAllByProject_IdOrderByTargetDateAsc(Long projectId);

    Optional<ProjectMilestone> findByIdAndProject_Id(Long id, Long projectId);

    long countByProject_Id(Long projectId);

    long countByProject_IdAndStatus(Long projectId, ProjectMilestoneStatus status);
}
