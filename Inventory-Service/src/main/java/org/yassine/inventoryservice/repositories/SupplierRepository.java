package org.yassine.inventoryservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.inventoryservice.entities.Supplier;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    List<Supplier> findAllByActiveTrueOrderByNameAsc();

    List<Supplier> findAllByOrderByNameAsc();
}
