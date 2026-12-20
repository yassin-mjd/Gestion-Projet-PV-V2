package org.yassine.requestservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.yassine.requestservice.entities.CustomerRequest;
import org.yassine.requestservice.enums.RequestStatus;

import java.util.List;

@RepositoryRestResource(exported = false)
public interface CustomerRequestRepository extends JpaRepository<CustomerRequest, Long> {

    List<CustomerRequest> findAllByOrderByCreatedAtDesc();

    List<CustomerRequest> findAllByStatusOrderByCreatedAtDesc(
            RequestStatus status
    );

    List<CustomerRequest> findAllByClientIdOrderByCreatedAtDesc(Long clientId);

    List<CustomerRequest> findAllByClientIdAndStatusOrderByCreatedAtDesc(
            Long clientId,
            RequestStatus status
    );

    List<CustomerRequest> findAllByAssignedProjectManagerIdOrStatusOrderByCreatedAtDesc(
            Long projectManagerId,
            RequestStatus status
    );

    List<CustomerRequest> findAllByAssignedProjectManagerIdAndStatusOrderByCreatedAtDesc(
            Long projectManagerId,
            RequestStatus status
    );
}
