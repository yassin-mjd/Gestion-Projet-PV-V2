package org.yassine.commercialservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.commercialservice.entities.PaymentTerm;

public interface PaymentTermRepository extends JpaRepository<PaymentTerm, Long> {
}