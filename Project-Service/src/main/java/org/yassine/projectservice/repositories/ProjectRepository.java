package org.yassine.projectservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.projectservice.entities.Project;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    Optional<Project> findByQuoteId(Long quoteId);

    List<Project> findAllByClientIdOrderByCreatedAtDesc(Long clientId);

    List<Project> findAllByProjectManagerIdOrderByCreatedAtDesc(Long projectManagerId);
}
