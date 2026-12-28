package org.yassine.commercialservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yassine.commercialservice.entities.Quote;
import org.yassine.commercialservice.enums.QuoteStatus;

import java.util.List;

public interface QuoteRepository extends JpaRepository<Quote, Long> {

    List<Quote> findAllByRequestIdOrderByCreatedAtDesc(Long requestId);

    List<Quote> findAllByClientIdOrderByCreatedAtDesc(Long clientId);

    List<Quote> findAllByStatusOrderByCreatedAtDesc(QuoteStatus status);
}