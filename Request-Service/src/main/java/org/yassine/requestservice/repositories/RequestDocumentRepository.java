package org.yassine.requestservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.yassine.requestservice.entities.RequestDocument;

import java.util.List;
import java.util.Optional;

@RepositoryRestResource(exported = false)
public interface RequestDocumentRepository extends JpaRepository<RequestDocument, Long> {

    List<RequestDocument> findAllByRequest_IdOrderByCreatedAtAsc(Long requestId);

    Optional<RequestDocument> findByIdAndRequest_Id(Long id, Long requestId);
}
