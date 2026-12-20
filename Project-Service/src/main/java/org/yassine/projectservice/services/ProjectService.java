package org.yassine.projectservice.services;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.projectservice.entities.Project;
import org.yassine.projectservice.enums.ProjectStatus;
import org.yassine.projectservice.enums.ProjectType;
import org.yassine.projectservice.integration.CommercialQuoteClient;
import org.yassine.projectservice.integration.CommercialQuoteDetails;
import org.yassine.projectservice.integration.CommercialPaymentTermDetails;
import org.yassine.projectservice.integration.RequestStatusClient;
import org.yassine.projectservice.repositories.ProjectRepository;
import org.yassine.projectservice.web.dto.CreateProjectRequest;
import org.yassine.projectservice.web.dto.ProjectResponse;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@Validated
public class ProjectService {

    private final ProjectRepository repository;
    private final CommercialQuoteClient commercialQuoteClient;
    private final RequestStatusClient requestStatusClient;
    private final ProjectPlanningService planningService;

    public ProjectService(
            ProjectRepository repository,
            CommercialQuoteClient commercialQuoteClient,
            RequestStatusClient requestStatusClient,
            ProjectPlanningService planningService
    ) {
        this.repository = repository;
        this.commercialQuoteClient = commercialQuoteClient;
        this.requestStatusClient = requestStatusClient;
        this.planningService = planningService;
    }

    public ProjectResponse createFromAcceptedQuote(
            @NotNull @Valid CreateProjectRequest command,
            @NotNull @Positive Long projectManagerId,
            @NotNull String accessToken
    ) {
        if (command.plannedEndDate().isBefore(command.plannedStartDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de fin prévue doit suivre la date de début."
            );
        }

        Project existingProject = repository.findByQuoteId(command.quoteId())
                .orElse(null);
        if (existingProject != null) {
            if (!existingProject.getProjectManagerId().equals(projectManagerId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Ce devis est déjà associé à un projet géré par un autre chef de projet."
                );
            }
            requestStatusClient.markConvertedToProject(
                    existingProject.getRequestId(),
                    existingProject.getClientId(),
                    projectManagerId,
                    accessToken
            );
            return ProjectResponse.from(existingProject);
        }

        CommercialQuoteDetails quote = commercialQuoteClient.findById(
                command.quoteId(),
                accessToken
        );
        validateQuote(quote, command.quoteId());

        Project project = new Project();
        project.setQuoteId(quote.id());
        project.setRequestId(quote.requestId());
        project.setClientId(quote.clientId());
        project.setProjectManagerId(projectManagerId);
        project.setName(command.name().trim());
        project.setProjectType(ProjectType.valueOf(quote.quoteType()));
        project.setBudgetAmount(quote.totalAmount());
        project.setCurrency(quote.currency().toUpperCase(Locale.ROOT));
        project.setStatus(ProjectStatus.PLANNED);
        project.setPlannedStartDate(command.plannedStartDate());
        project.setPlannedEndDate(command.plannedEndDate());

        Project savedProject = repository.save(project);
        requestStatusClient.markConvertedToProject(
                savedProject.getRequestId(),
                savedProject.getClientId(),
                projectManagerId,
                accessToken
        );
        return ProjectResponse.from(savedProject);
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(@NotNull @Positive Long projectId) {
        return ProjectResponse.from(getProject(projectId));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findAll() {
        return repository.findAll().stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findByClientId(@NotNull @Positive Long clientId) {
        return repository.findAllByClientIdOrderByCreatedAtDesc(clientId).stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> findByProjectManagerId(
            @NotNull @Positive Long projectManagerId
    ) {
        return repository.findAllByProjectManagerIdOrderByCreatedAtDesc(projectManagerId)
                .stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional
    public ProjectResponse changeStatus(
            @NotNull @Positive Long projectId,
            @NotNull ProjectStatus newStatus,
            @NotNull @Positive Long actorId,
            boolean admin
    ) {
        Project project = getProject(projectId);
        if (!admin && !project.getProjectManagerId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce projet est assigné à un autre chef de projet."
            );
        }
        if (!isAllowedTransition(project.getStatus(), newStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cette transition de statut n'est pas autorisée."
            );
        }
        if (newStatus == ProjectStatus.COMPLETED) {
            planningService.requireReadyToClose(projectId);
        }

        if (newStatus == ProjectStatus.IN_PROGRESS && project.getStartedAt() == null) {
            project.setStartedAt(LocalDateTime.now());
        }
        if (newStatus == ProjectStatus.COMPLETED) {
            project.setCompletedAt(LocalDateTime.now());
        }
        project.setStatus(newStatus);
        return ProjectResponse.from(repository.save(project));
    }

    private void validateQuote(CommercialQuoteDetails quote, Long quoteId) {
        if (quote.id() == null
                || !quote.id().equals(quoteId)
                || quote.requestId() == null
                || quote.requestId() <= 0
                || quote.clientId() == null
                || quote.clientId() <= 0
                || quote.totalAmount() == null
                || quote.totalAmount().signum() < 0
                || quote.currency() == null
                || !quote.currency().matches("[A-Za-z]{3}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Commercial-Service a retourné des informations de devis invalides."
            );
        }
        if (!"ACCEPTED".equals(quote.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le devis doit être accepté avant la création d'un projet."
            );
        }
        validateAdvancePayment(quote);
        try {
            ProjectType.valueOf(quote.quoteType());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Commercial-Service a retourné un type de devis inconnu."
            );
        }
    }

    private void validateAdvancePayment(CommercialQuoteDetails quote) {
        if (!"INSTALLATION".equals(quote.quoteType())) {
            return;
        }
        if (quote.paymentTerms() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Commercial-Service n'a pas retourné les échéances du devis."
            );
        }
        List<CommercialPaymentTermDetails> advances = quote.paymentTerms().stream()
                .filter(term -> "QUOTE_ACCEPTANCE".equals(term.trigger()))
                .toList();
        if (advances.size() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Le devis d'installation doit contenir une seule échéance d'avance."
            );
        }
        CommercialPaymentTermDetails advance = advances.getFirst();
        if (advance.id() == null
                || advance.id() <= 0
                || advance.percentage() == null
                || advance.percentage().compareTo(new java.math.BigDecimal("20.00")) != 0
                || advance.amount() == null
                || advance.amount().signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "L'échéance d'avance du devis est invalide."
            );
        }
        if (!"PAID".equals(advance.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "L'avance de 20 % doit être confirmée avant la création du projet."
            );
        }
    }

    private Project getProject(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Projet introuvable."
                ));
    }

    private boolean isAllowedTransition(ProjectStatus current, ProjectStatus next) {
        return switch (current) {
            case PLANNED -> next == ProjectStatus.IN_PROGRESS
                    || next == ProjectStatus.CANCELLED;
            case IN_PROGRESS -> next == ProjectStatus.ON_HOLD
                    || next == ProjectStatus.COMPLETED
                    || next == ProjectStatus.CANCELLED;
            case ON_HOLD -> next == ProjectStatus.IN_PROGRESS
                    || next == ProjectStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
