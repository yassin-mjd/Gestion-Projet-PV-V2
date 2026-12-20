package org.yassine.requestservice.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.requestservice.entities.CustomerRequest;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.enums.RequestType;
import org.yassine.requestservice.repositories.CustomerRequestRepository;
import org.yassine.requestservice.web.dto.CreateCustomerRequest;
import org.yassine.requestservice.web.dto.CustomerRequestResponse;

import java.util.List;

@Service
@Validated
@Transactional
public class CustomerRequestService {

    private final CustomerRequestRepository repository;

    public CustomerRequestService(CustomerRequestRepository repository) {
        this.repository = repository;
    }

    public CustomerRequestResponse create(
            @NotNull Long clientId,
            @NotNull @Valid CreateCustomerRequest command
    ) {
        if (command.requestType() == RequestType.INSTALLATION
                && command.installationType() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le type d'installation est obligatoire."
            );
        }

        CustomerRequest request = new CustomerRequest();
        request.setClientId(clientId);
        request.setRequestType(command.requestType());
        request.setInstallationType(command.installationType());
        request.setCity(command.city().trim());
        request.setSiteAddress(command.siteAddress());
        request.setDescription(command.description().trim());
        request.setStatus(RequestStatus.SUBMITTED);

        return CustomerRequestResponse.from(repository.save(request));
    }

    @Transactional(readOnly = true)
    public List<CustomerRequestResponse> findAll(RequestStatus status) {
        List<CustomerRequest> requests = status == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findAllByStatusOrderByCreatedAtDesc(status);

        return requests.stream()
                .map(CustomerRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerRequestResponse> findByClientId(
            @NotNull @Positive Long clientId,
            RequestStatus status
    ) {
        List<CustomerRequest> requests = status == null
                ? repository.findAllByClientIdOrderByCreatedAtDesc(clientId)
                : repository.findAllByClientIdAndStatusOrderByCreatedAtDesc(
                        clientId,
                        status
                );

        return requests.stream()
                .map(CustomerRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerRequestResponse findById(Long id) {
        CustomerRequest request = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable."
                ));

        return CustomerRequestResponse.from(request);
    }

    public CustomerRequestResponse changeStatus(
            @NotNull @Positive Long requestId,
            @NotNull RequestStatus newStatus,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager
    ) {
        CustomerRequest request = getRequest(requestId);
        RequestStatus currentStatus = request.getStatus();

        if (!isAllowedTransition(currentStatus, newStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cette transition de statut n'est pas autorisée."
            );
        }

        if (newStatus == RequestStatus.ASSIGNED_TO_PROJECT_MANAGER) {
            if (!projectManager) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Seul un chef de projet peut s'assigner une demande."
                );
            }
            request.setAssignedProjectManagerId(actorId);
        } else if (!admin
                && request.getAssignedProjectManagerId() != null
                && !request.getAssignedProjectManagerId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette demande est assignée à un autre chef de projet."
            );
        }

        request.setStatus(newStatus);
        return CustomerRequestResponse.from(repository.save(request));
    }

    public CustomerRequestResponse cancelByClient(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long clientId
    ) {
        CustomerRequest request = getRequest(requestId);

        if (!request.getClientId().equals(clientId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vous ne pouvez pas annuler cette demande."
            );
        }
        if (request.getStatus() != RequestStatus.SUBMITTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Une demande peut être annulée par son client seulement avant son traitement."
            );
        }

        request.setStatus(RequestStatus.CANCELLED);
        return CustomerRequestResponse.from(repository.save(request));
    }

    private CustomerRequest getRequest(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable."
                ));
    }

    private boolean isAllowedTransition(RequestStatus current, RequestStatus next) {
        return switch (current) {
            case SUBMITTED -> next == RequestStatus.ASSIGNED_TO_PROJECT_MANAGER
                    || next == RequestStatus.CANCELLED;
            case ASSIGNED_TO_PROJECT_MANAGER -> next == RequestStatus.TECHNICAL_STUDY_IN_PROGRESS
                    || next == RequestStatus.SITE_VISIT_SCHEDULED
                    || next == RequestStatus.CANCELLED;
            case TECHNICAL_STUDY_IN_PROGRESS -> next == RequestStatus.SITE_VISIT_SCHEDULED
                    || next == RequestStatus.TECHNICAL_STUDY_COMPLETED
                    || next == RequestStatus.CANCELLED;
            case SITE_VISIT_SCHEDULED -> next == RequestStatus.TECHNICAL_STUDY_IN_PROGRESS
                    || next == RequestStatus.TECHNICAL_STUDY_COMPLETED
                    || next == RequestStatus.CANCELLED;
            case TECHNICAL_STUDY_COMPLETED -> next == RequestStatus.CANCELLED
                    || next == RequestStatus.CONVERTED_TO_PROJECT;
            case CANCELLED, CONVERTED_TO_PROJECT -> false;
        };
    }
}
