package org.yassine.commercialservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.commercialservice.entities.Payment;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findAllByPaymentTerm_IdOrderByIdAsc(Long paymentTermId);

    boolean existsByTransactionReference(String transactionReference);
}