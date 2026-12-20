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
import org.yassine.requestservice.entities.RequestStatusHistory;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.enums.RequestType;
import org.yassine.requestservice.integration.UserDirectoryClient;
import org.yassine.requestservice.repositories.CustomerRequestRepository;
import org.yassine.requestservice.repositories.RequestStatusHistoryRepository;
import org.yassine.requestservice.web.dto.ScheduleSiteVisitRequest;
import org.yassine.requestservice.web.dto.TechnicalStudyRequest;
import org.yassine.requestservice.web.dto.CreateCustomerRequest;
import org.yassine.requestservice.web.dto.CustomerRequestResponse;
import org.yassine.requestservice.web.dto.RequestStatusHistoryResponse;

import java.util.List;

@Service
@Validated
@Transactional
public class CustomerRequestService {

    private final CustomerRequestRepository repository;
    private final RequestStatusHistoryRepository historyRepository;
    private final UserDirectoryClient userDirectoryClient;

    public CustomerRequestService(
            CustomerRequestRepository repository,
            RequestStatusHistoryRepository historyRepository,
            UserDirectoryClient userDirectoryClient
    ) {
        this.repository = repository;
        this.historyRepository = historyRepository;
        this.userDirectoryClient = userDirectoryClient;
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

        CustomerRequest saved = repository.save(request);
        recordStatusChange(saved, null, RequestStatus.SUBMITTED, clientId, "Demande créée.");
        return CustomerRequestResponse.from(saved);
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
    public List<CustomerRequestResponse> findForProjectManager(Long projectManagerId, RequestStatus status) {
        List<CustomerRequest> requests = status == null
                ? repository.findAllByAssignedProjectManagerIdOrStatusOrderByCreatedAtDesc(
                        projectManagerId,
                        RequestStatus.SUBMITTED
                )
                : status == RequestStatus.SUBMITTED
                        ? repository.findAllByStatusOrderByCreatedAtDesc(status)
                        : repository.findAllByAssignedProjectManagerIdAndStatusOrderByCreatedAtDesc(
                                projectManagerId,
                                status
                        );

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
            boolean projectManager,
            String note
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
                        "Un administrateur doit utiliser l'endpoint d'affectation avec un chef de projet."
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
        if (newStatus == RequestStatus.TECHNICAL_STUDY_COMPLETED) {
            boolean missingInstallationEstimate = request.getRequestType() == RequestType.INSTALLATION
                    && (request.getEstimatedCapacityKw() == null || request.getEstimatedBudget() == null);
            if (request.getTechnicalStudyNotes() == null
                    || request.getTechnicalStudyNotes().isBlank()
                    || missingInstallationEstimate) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Complétez les notes de l'étude et les estimations de l'installation avant de la terminer."
                );
            }
            request.setTechnicalStudyCompletedAt(java.time.LocalDateTime.now());
        }
        CustomerRequest saved = repository.save(request);
        recordStatusChange(saved, currentStatus, newStatus, actorId, note);
        return CustomerRequestResponse.from(saved);
    }

    public CustomerRequestResponse assignProjectManager(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long projectManagerId,
            @NotNull @Positive Long adminId,
            String accessToken,
            String note
    ) {
        CustomerRequest request = getRequest(requestId);
        if (request.getStatus() != RequestStatus.SUBMITTED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seule une demande soumise peut être affectée à un chef de projet."
            );
        }
        if (!userDirectoryClient.isProjectManager(projectManagerId, accessToken)) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "L'utilisateur choisi n'est pas un chef de projet."
            );
        }

        request.setAssignedProjectManagerId(projectManagerId);
        request.setStatus(RequestStatus.ASSIGNED_TO_PROJECT_MANAGER);
        CustomerRequest saved = repository.save(request);
        recordStatusChange(
                saved,
                RequestStatus.SUBMITTED,
                RequestStatus.ASSIGNED_TO_PROJECT_MANAGER,
                adminId,
                note == null || note.isBlank()
                        ? "Affectée au chef de projet " + projectManagerId + "."
                        : note.trim()
        );
        return CustomerRequestResponse.from(saved);
    }

    public CustomerRequestResponse saveTechnicalStudy(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long projectManagerId,
            @NotNull @Valid TechnicalStudyRequest command
    ) {
        CustomerRequest request = requireAssignedProjectManager(requestId, projectManagerId);
        if (request.getStatus() != RequestStatus.TECHNICAL_STUDY_IN_PROGRESS
                && request.getStatus() != RequestStatus.SITE_VISIT_SCHEDULED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "L'étude peut être modifiée lorsqu'elle est en cours ou qu'une visite est planifiée."
            );
        }
        request.setTechnicalStudyNotes(command.notes().trim());
        request.setEstimatedCapacityKw(command.estimatedCapacityKw());
        request.setEstimatedBudget(command.estimatedBudget());
        request.setAvailableRoofAreaSqm(command.availableRoofAreaSqm());
        request.setMonthlyConsumptionKwh(command.monthlyConsumptionKwh());
        request.setRequestedBatteryCapacityKwh(command.requestedBatteryCapacityKwh());
        request.setGridConnectionAvailable(command.gridConnectionAvailable());
        request.setTechnicalConstraints(
                command.technicalConstraints() == null || command.technicalConstraints().isBlank()
                        ? null
                        : command.technicalConstraints().trim()
        );
        return CustomerRequestResponse.from(repository.save(request));
    }

    public CustomerRequestResponse scheduleSiteVisit(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long projectManagerId,
            @NotNull @Valid ScheduleSiteVisitRequest command
    ) {
        CustomerRequest request = requireAssignedProjectManager(requestId, projectManagerId);
        RequestStatus currentStatus = request.getStatus();
        if (currentStatus != RequestStatus.ASSIGNED_TO_PROJECT_MANAGER
                && currentStatus != RequestStatus.TECHNICAL_STUDY_IN_PROGRESS
                && currentStatus != RequestStatus.SITE_VISIT_SCHEDULED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Une visite ne peut pas être planifiée à cette étape de la demande."
            );
        }
        request.setSiteVisitScheduledAt(command.scheduledAt());
        request.setSiteVisitAddress(command.address().trim());
        request.setSiteVisitNotes(command.notes() == null ? null : command.notes().trim());
        request.setStatus(RequestStatus.SITE_VISIT_SCHEDULED);
        CustomerRequest saved = repository.save(request);
        recordStatusChange(
                saved,
                currentStatus,
                RequestStatus.SITE_VISIT_SCHEDULED,
                projectManagerId,
                (currentStatus == RequestStatus.SITE_VISIT_SCHEDULED
                        ? "Site visit updated: "
                        : "Site visit scheduled: ") + command.scheduledAt() + "."
        );
        return CustomerRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<RequestStatusHistoryResponse> findHistory(Long requestId) {
        getRequest(requestId);
        return historyRepository.findAllByRequestIdOrderByChangedAtAscIdAsc(requestId)
                .stream()
                .map(RequestStatusHistoryResponse::from)
                .toList();
    }

    public CustomerRequestResponse cancelByClient(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long clientId,
            String note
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
        CustomerRequest saved = repository.save(request);
        recordStatusChange(
                saved,
                RequestStatus.SUBMITTED,
                RequestStatus.CANCELLED,
                clientId,
                note == null || note.isBlank() ? "Annulée par le client." : note.trim()
        );
        return CustomerRequestResponse.from(saved);
    }

    private CustomerRequest getRequest(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable."
                ));
    }

    private CustomerRequest requireAssignedProjectManager(Long requestId, Long projectManagerId) {
        CustomerRequest request = getRequest(requestId);
        if (!projectManagerId.equals(request.getAssignedProjectManagerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Seul le chef de projet affecté peut modifier cette demande."
            );
        }
        return request;
    }

    private void recordStatusChange(
            CustomerRequest request,
            RequestStatus previousStatus,
            RequestStatus status,
            Long actorId,
            String note
    ) {
        historyRepository.save(new RequestStatusHistory(
                request.getId(),
                previousStatus,
                status,
                actorId,
                note == null || note.isBlank() ? null : note.trim()
        ));
    }

    private boolean isAllowedTransition(RequestStatus current, RequestStatus next) {
        return switch (current) {
            case SUBMITTED -> next == RequestStatus.ASSIGNED_TO_PROJECT_MANAGER
                    || next == RequestStatus.CANCELLED;
            case ASSIGNED_TO_PROJECT_MANAGER -> next == RequestStatus.TECHNICAL_STUDY_IN_PROGRESS
                    || next == RequestStatus.CANCELLED;
            case TECHNICAL_STUDY_IN_PROGRESS -> next == RequestStatus.TECHNICAL_STUDY_COMPLETED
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
