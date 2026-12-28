package org.yassine.requestservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.yassine.requestservice.entities.RequestStatusHistory;

import java.util.List;

@RepositoryRestResource(exported = false)
public interface RequestStatusHistoryRepository extends JpaRepository<RequestStatusHistory, Long> {

    List<RequestStatusHistory> findAllByRequestIdOrderByChangedAtAscIdAsc(Long requestId);
}
