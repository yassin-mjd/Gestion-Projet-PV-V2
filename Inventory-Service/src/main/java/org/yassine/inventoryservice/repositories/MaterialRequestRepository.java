package org.yassine.inventoryservice.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.yassine.inventoryservice.entities.MaterialRequest;

import java.util.List;
import java.util.Optional;

public interface MaterialRequestRepository extends JpaRepository<MaterialRequest, Long> {

    List<MaterialRequest> findAllByOrderByCreatedAtDesc();

    List<MaterialRequest> findAllByProjectManagerIdOrderByCreatedAtDesc(Long projectManagerId);

    List<MaterialRequest> findAllByTechnicianIdOrderByCreatedAtDesc(Long technicianId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from MaterialRequest request where request.id = :id")
    Optional<MaterialRequest> findByIdForUpdate(@Param("id") Long id);
}
