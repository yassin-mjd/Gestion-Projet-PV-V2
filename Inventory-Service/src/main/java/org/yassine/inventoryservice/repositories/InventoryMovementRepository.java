package org.yassine.inventoryservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.inventoryservice.entities.InventoryMovement;

import java.util.List;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {

    List<InventoryMovement> findAllByItem_IdOrderByCreatedAtDesc(Long itemId);

    boolean existsByItem_Id(Long itemId);
}
