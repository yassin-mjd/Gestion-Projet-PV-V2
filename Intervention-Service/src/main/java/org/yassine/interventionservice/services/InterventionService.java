package org.yassine.interventionservice.services;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.interventionservice.entities.Intervention;
import org.yassine.interventionservice.enums.InterventionStatus;
import org.yassine.interventionservice.integration.InventoryClient;
import org.yassine.interventionservice.integration.IdentityClient;
import org.yassine.interventionservice.integration.ProjectClient;
import org.yassine.interventionservice.integration.ProjectDetails;
import org.yassine.interventionservice.repositories.InterventionRepository;
import org.yassine.interventionservice.web.dto.ChangeInterventionStatusRequest;
import org.yassine.interventionservice.web.dto.CreateInterventionRequest;
import org.yassine.interventionservice.web.dto.InterventionResponse;
import org.yassine.interventionservice.web.dto.UpdateInterventionRequest;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Validated
public class InterventionService {

    private final InterventionRepository repository;
    private final ProjectClient projectClient;
    private final InventoryClient inventoryClient;
    private final IdentityClient identityClient;

    public InterventionService(
            InterventionRepository repository,
            ProjectClient projectClient,
            InventoryClient inventoryClient,
            IdentityClient identityClient
    ) {
        this.repository = repository;
        this.projectClient = projectClient;
        this.inventoryClient = inventoryClient;
        this.identityClient = identityClient;
    }

    @Transactional
    public InterventionResponse create(
            @NotNull @Valid CreateInterventionRequest command,
            @NotNull @Positive Long projectManagerId,
            @NotNull String accessToken
    ) {
        validateSchedule(command.scheduledStartAt(), command.scheduledEndAt());
        ProjectDetails project = projectClient.findById(command.projectId(), accessToken);
        validateProject(project, command.projectId(), projectManagerId);
        validateTechnician(command.technicianId(), accessToken);
        requireNoScheduleConflict(command.technicianId(), command.scheduledStartAt(), command.scheduledEndAt(), null);

        Intervention intervention = new Intervention();
        intervention.setProjectId(project.id());
        intervention.setClientId(project.clientId());
        intervention.setProjectManagerId(projectManagerId);
        intervention.setAssignedTechnicianId(command.technicianId());
        intervention.setTitle(command.title().trim());
        intervention.setType(command.type());
        intervention.setDescription(clean(command.description()));
        intervention.setScheduledStartAt(command.scheduledStartAt());
        intervention.setScheduledEndAt(command.scheduledEndAt());
        intervention.setStatus(InterventionStatus.PLANNED);
        return InterventionResponse.from(repository.save(intervention));
    }

    @Transactional(readOnly = true)
    public List<InterventionResponse> findAll(
            InterventionStatus status,
            Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician
    ) {
        return repository.findAllByOrderByScheduledStartAtAsc().stream()
                .filter(intervention -> admin
                        || (projectManager && intervention.getProjectManagerId().equals(actorId))
                        || (technician && actorId.equals(intervention.getAssignedTechnicianId())))
                .filter(intervention -> status == null || intervention.getStatus() == status)
                .map(InterventionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public InterventionResponse findById(@NotNull @Positive Long interventionId) {
        return InterventionResponse.from(getIntervention(interventionId));
    }

    @Transactional
    public InterventionResponse update(
            @NotNull @Positive Long interventionId,
            @NotNull @Valid UpdateInterventionRequest command,
            @NotNull @Positive Long actorId,
            boolean admin,
            @NotNull String accessToken
    ) {
        Intervention intervention = getIntervention(interventionId);
        requireProjectManagerAccess(intervention, actorId, admin);
        if (intervention.getStatus() != InterventionStatus.PLANNED
                && intervention.getStatus() != InterventionStatus.SCHEDULED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Une intervention commencée ou terminée ne peut plus être replanifiée."
            );
        }
        validateSchedule(command.scheduledStartAt(), command.scheduledEndAt());
        validateTechnician(command.technicianId(), accessToken);
        requireNoScheduleConflict(command.technicianId(), command.scheduledStartAt(), command.scheduledEndAt(), interventionId);

        intervention.setTitle(command.title().trim());
        intervention.setType(command.type());
        intervention.setDescription(clean(command.description()));
        intervention.setScheduledStartAt(command.scheduledStartAt());
        intervention.setScheduledEndAt(command.scheduledEndAt());
        intervention.setAssignedTechnicianId(command.technicianId());
        if (intervention.getStatus() == InterventionStatus.SCHEDULED
                && intervention.getAssignedTechnicianId() == null) {
            intervention.setStatus(InterventionStatus.PLANNED);
        }
        return InterventionResponse.from(repository.save(intervention));
    }

    @Transactional
    public InterventionResponse changeStatus(
            @NotNull @Positive Long interventionId,
            @NotNull @Valid ChangeInterventionStatusRequest command,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician,
            @NotNull String accessToken
    ) {
        Intervention intervention = getIntervention(interventionId);
        authorizeStatusChange(intervention, actorId, admin, projectManager, technician, command.status());

        if (intervention.getStatus() == command.status()) {
            return InterventionResponse.from(intervention);
        }
        if (!isAllowedTransition(intervention.getStatus(), command.status())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cette transition de statut n'est pas autorisée."
            );
        }
        if (command.status() == InterventionStatus.SCHEDULED
                && intervention.getAssignedTechnicianId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un technicien doit être affecté avant de planifier l'intervention."
            );
        }
        if (command.status() == InterventionStatus.IN_PROGRESS
                && intervention.getAssignedTechnicianId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un technicien doit être affecté avant le début de l'intervention."
            );
        }
        if ((command.status() == InterventionStatus.PENDING_VALIDATION
                || command.status() == InterventionStatus.COMPLETED)
                && (command.completionReport() == null || command.completionReport().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le compte rendu est obligatoire pour clôturer l'intervention."
            );
        }
        if (command.status() == InterventionStatus.CORRECTION_REQUESTED
                && (command.correctionNote() == null || command.correctionNote().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Un commentaire est obligatoire pour demander une correction."
            );
        }

        if (command.status() == InterventionStatus.PENDING_VALIDATION
                || command.status() == InterventionStatus.COMPLETED) {
            intervention.setCompletionReport(command.completionReport().trim());
            intervention.setCompletedAt(LocalDateTime.now());
            intervention.setCorrectionNote(null);
        } else if (command.status() == InterventionStatus.CORRECTION_REQUESTED) {
            intervention.setCorrectionNote(command.correctionNote().trim());
        } else if (command.status() == InterventionStatus.VALIDATED) {
            inventoryClient.consumeReservations(interventionId, accessToken);
            intervention.setValidatedById(actorId);
            intervention.setValidatedAt(LocalDateTime.now());
        } else if (command.status() == InterventionStatus.CANCELLED) {
            inventoryClient.releaseReservations(interventionId, accessToken);
        }
        if (command.status() == InterventionStatus.IN_PROGRESS && intervention.getStartedAt() == null) {
            intervention.setStartedAt(LocalDateTime.now());
        }

        intervention.setStatus(command.status());
        return InterventionResponse.from(repository.save(intervention));
    }

    private void validateProject(ProjectDetails project, Long expectedId, Long projectManagerId) {
        if (project.id() == null
                || !expectedId.equals(project.id())
                || project.clientId() == null
                || project.clientId() <= 0
                || project.projectManagerId() == null
                || project.status() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Project-Service a retourné des informations de projet invalides."
            );
        }
        if (!projectManagerId.equals(project.projectManagerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce projet est géré par un autre chef de projet."
            );
        }
        if (!"PLANNED".equals(project.status()) && !"IN_PROGRESS".equals(project.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Une intervention ne peut être créée que pour un projet planifié ou en cours."
            );
        }
    }

    private void validateSchedule(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de fin doit être postérieure à la date de début."
            );
        }
    }

    private void validateTechnician(Long technicianId, String accessToken) {
        if (technicianId != null) {
            identityClient.requireTechnician(technicianId, accessToken);
        }
    }

    private void requireNoScheduleConflict(
            Long technicianId,
            LocalDateTime scheduledStartAt,
            LocalDateTime scheduledEndAt,
            Long excludedInterventionId
    ) {
        if (technicianId == null) {
            return;
        }
        boolean conflict = repository.existsScheduleConflict(
                technicianId,
                List.of(
                        InterventionStatus.PLANNED,
                        InterventionStatus.SCHEDULED,
                        InterventionStatus.IN_PROGRESS
                ),
                excludedInterventionId,
                scheduledStartAt,
                scheduledEndAt
        );
        if (conflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le technicien a déjà une intervention prévue sur cette période."
            );
        }
    }

    private void authorizeStatusChange(
            Intervention intervention,
            Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician,
            InterventionStatus next
    ) {
        if (admin) {
            return;
        }
        if (projectManager) {
            requireProjectManagerAccess(intervention, actorId, false);
            if (next == InterventionStatus.PENDING_VALIDATION) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Seul le technicien affecté peut soumettre son compte rendu."
                );
            }
            return;
        }
        if (!technician || !actorId.equals(intervention.getAssignedTechnicianId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez pas modifier cette intervention.");
        }
        if (next != InterventionStatus.IN_PROGRESS && next != InterventionStatus.PENDING_VALIDATION) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Un technicien peut seulement démarrer ou clôturer son intervention."
            );
        }
    }

    private void requireProjectManagerAccess(Intervention intervention, Long actorId, boolean admin) {
        if (!admin && !actorId.equals(intervention.getProjectManagerId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cette intervention est gérée par un autre chef de projet."
            );
        }
    }

    private Intervention getIntervention(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Intervention introuvable."));
    }

    private boolean isAllowedTransition(InterventionStatus current, InterventionStatus next) {
        return switch (current) {
            case PLANNED -> next == InterventionStatus.SCHEDULED
                    || next == InterventionStatus.CANCELLED;
            case SCHEDULED -> next == InterventionStatus.IN_PROGRESS
                    || next == InterventionStatus.CANCELLED;
            case IN_PROGRESS -> next == InterventionStatus.PENDING_VALIDATION
                    || next == InterventionStatus.CANCELLED;
            case PENDING_VALIDATION -> next == InterventionStatus.VALIDATED
                    || next == InterventionStatus.CORRECTION_REQUESTED
                    || next == InterventionStatus.CANCELLED;
            case CORRECTION_REQUESTED -> next == InterventionStatus.PENDING_VALIDATION
                    || next == InterventionStatus.CANCELLED;
            case COMPLETED -> next == InterventionStatus.VALIDATED
                    || next == InterventionStatus.CORRECTION_REQUESTED;
            case VALIDATED, CANCELLED -> false;
        };
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
