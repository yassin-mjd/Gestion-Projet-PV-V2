package org.yassine.commercialservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.yassine.commercialservice.entities.Invoice;

import java.util.List;
import java.util.Optional;

@RepositoryRestResource(exported = false)
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByPayment_Id(Long paymentId);

    List<Invoice> findAllByOrderByIssuedAtDesc();

    List<Invoice> findAllByClientIdOrderByIssuedAtDesc(Long clientId);
}
