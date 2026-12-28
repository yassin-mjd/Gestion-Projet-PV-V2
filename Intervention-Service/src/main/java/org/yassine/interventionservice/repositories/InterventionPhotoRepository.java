package org.yassine.interventionservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.interventionservice.entities.InterventionPhoto;

import java.util.List;
import java.util.Optional;

public interface InterventionPhotoRepository extends JpaRepository<InterventionPhoto, Long> {

    List<InterventionPhoto> findAllByIntervention_IdOrderByCreatedAtAsc(Long interventionId);

    Optional<InterventionPhoto> findByIdAndIntervention_Id(Long id, Long interventionId);
}
