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
import org.yassine.projectservice.entities.ProjectMilestone;
import org.yassine.projectservice.entities.ProjectTask;
import org.yassine.projectservice.enums.ProjectMilestoneStatus;
import org.yassine.projectservice.enums.ProjectStatus;
import org.yassine.projectservice.enums.ProjectTaskStatus;
import org.yassine.projectservice.integration.IdentityClient;
import org.yassine.projectservice.repositories.ProjectMilestoneRepository;
import org.yassine.projectservice.repositories.ProjectRepository;
import org.yassine.projectservice.repositories.ProjectTaskRepository;
import org.yassine.projectservice.web.dto.ChangeProjectMilestoneStatusRequest;
import org.yassine.projectservice.web.dto.ChangeProjectTaskStatusRequest;
import org.yassine.projectservice.web.dto.CreateProjectMilestoneRequest;
import org.yassine.projectservice.web.dto.CreateProjectTaskRequest;
import org.yassine.projectservice.web.dto.ProjectMilestoneResponse;
import org.yassine.projectservice.web.dto.ProjectProgressResponse;
import org.yassine.projectservice.web.dto.ProjectTaskResponse;
import org.yassine.projectservice.web.dto.UpdateProjectMilestoneRequest;
import org.yassine.projectservice.web.dto.UpdateProjectTaskRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Validated
public class ProjectPlanningService {

    private final ProjectRepository projectRepository;
    private final ProjectTaskRepository taskRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final IdentityClient identityClient;

    public ProjectPlanningService(
            ProjectRepository projectRepository,
            ProjectTaskRepository taskRepository,
            ProjectMilestoneRepository milestoneRepository,
            IdentityClient identityClient
    ) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.milestoneRepository = milestoneRepository;
        this.identityClient = identityClient;
    }

    @Transactional
    public ProjectTaskResponse createTask(
            @NotNull @Positive Long projectId,
            @NotNull @Valid CreateProjectTaskRequest command,
            @NotNull @Positive Long actorId,
            boolean admin,
            @NotNull String accessToken
    ) {
        Project project = getProject(projectId);
        requireProjectManager(project, actorId, admin);
        requireOpenProject(project);
        validateTaskDates(project, command.plannedStartDate(), command.dueDate());
        validateTechnician(command.technicianId(), accessToken);

        ProjectTask task = new ProjectTask();
        task.setProject(project);
        task.setTitle(command.title().trim());
        task.setDescription(clean(command.description()));
        task.setAssignedTechnicianId(command.technicianId());
        task.setPlannedStartDate(command.plannedStartDate());
        task.setDueDate(command.dueDate());
        return ProjectTaskResponse.from(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<ProjectTaskResponse> findTasks(
            @NotNull @Positive Long projectId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager,
            boolean client,
            boolean technician
    ) {
        Project project = getProject(projectId);
        requireProjectReadAccess(project, actorId, admin, projectManager, client, technician);
        List<ProjectTask> tasks = technician && !admin && !projectManager && !client
                ? taskRepository.findAllByProject_IdAndAssignedTechnicianIdOrderByDueDateAsc(projectId, actorId)
                : taskRepository.findAllByProject_IdOrderByDueDateAsc(projectId);
        return tasks.stream().map(ProjectTaskResponse::from).toList();
    }

    @Transactional
    public ProjectTaskResponse updateTask(
            @NotNull @Positive Long projectId,
            @NotNull @Positive Long taskId,
            @NotNull @Valid UpdateProjectTaskRequest command,
            @NotNull @Positive Long actorId,
            boolean admin,
            @NotNull String accessToken
    ) {
        Project project = getProject(projectId);
        requireProjectManager(project, actorId, admin);
        requireOpenProject(project);
        ProjectTask task = getTask(projectId, taskId);
        if (task.getStatus() != ProjectTaskStatus.PLANNED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seule une tâche planifiée peut être modifiée."
            );
        }
        validateTaskDates(project, command.plannedStartDate(), command.dueDate());
        validateTechnician(command.technicianId(), accessToken);

        task.setTitle(command.title().trim());
        task.setDescription(clean(command.description()));
        task.setAssignedTechnicianId(command.technicianId());
        task.setPlannedStartDate(command.plannedStartDate());
        task.setDueDate(command.dueDate());
        return ProjectTaskResponse.from(taskRepository.save(task));
    }

    @Transactional
    public ProjectTaskResponse changeTaskStatus(
            @NotNull @Positive Long projectId,
            @NotNull @Positive Long taskId,
            @NotNull @Valid ChangeProjectTaskStatusRequest command,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician
    ) {
        Project project = getProject(projectId);
        requireOpenProject(project);
        ProjectTask task = getTask(projectId, taskId);
        authorizeTaskStatusChange(project, task, actorId, admin, projectManager, technician, command.status());

        if (!isAllowedTaskTransition(task.getStatus(), command.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cette transition de statut est invalide.");
        }
        if (command.status() == ProjectTaskStatus.IN_PROGRESS
                && project.getStatus() != ProjectStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le projet doit être en cours avant le démarrage d'une tâche."
            );
        }

        task.setStatus(command.status());
        if (command.status() == ProjectTaskStatus.COMPLETED) {
            task.setCompletedAt(LocalDateTime.now());
        }
        return ProjectTaskResponse.from(taskRepository.save(task));
    }

    @Transactional
    public ProjectMilestoneResponse createMilestone(
            @NotNull @Positive Long projectId,
            @NotNull @Valid CreateProjectMilestoneRequest command,
            @NotNull @Positive Long actorId,
            boolean admin
    ) {
        Project project = getProject(projectId);
        requireProjectManager(project, actorId, admin);
        requireOpenProject(project);
        validateMilestoneDate(project, command.targetDate());

        ProjectMilestone milestone = new ProjectMilestone();
        milestone.setProject(project);
        milestone.setTitle(command.title().trim());
        milestone.setDescription(clean(command.description()));
        milestone.setTargetDate(command.targetDate());
        return ProjectMilestoneResponse.from(milestoneRepository.save(milestone));
    }

    @Transactional(readOnly = true)
    public List<ProjectMilestoneResponse> findMilestones(
            @NotNull @Positive Long projectId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager,
            boolean client,
            boolean technician
    ) {
        Project project = getProject(projectId);
        requireProjectReadAccess(project, actorId, admin, projectManager, client, technician);
        return milestoneRepository.findAllByProject_IdOrderByTargetDateAsc(projectId)
                .stream()
                .map(ProjectMilestoneResponse::from)
                .toList();
    }

    @Transactional
    public ProjectMilestoneResponse updateMilestone(
            @NotNull @Positive Long projectId,
            @NotNull @Positive Long milestoneId,
            @NotNull @Valid UpdateProjectMilestoneRequest command,
            @NotNull @Positive Long actorId,
            boolean admin
    ) {
        Project project = getProject(projectId);
        requireProjectManager(project, actorId, admin);
        requireOpenProject(project);
        ProjectMilestone milestone = getMilestone(projectId, milestoneId);
        if (milestone.getStatus() == ProjectMilestoneStatus.ACHIEVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Une étape atteinte ne peut plus être modifiée.");
        }
        validateMilestoneDate(project, command.targetDate());

        milestone.setTitle(command.title().trim());
        milestone.setDescription(clean(command.description()));
        milestone.setTargetDate(command.targetDate());
        return ProjectMilestoneResponse.from(milestoneRepository.save(milestone));
    }

    @Transactional
    public ProjectMilestoneResponse changeMilestoneStatus(
            @NotNull @Positive Long projectId,
            @NotNull @Positive Long milestoneId,
            @NotNull @Valid ChangeProjectMilestoneStatusRequest command,
            @NotNull @Positive Long actorId,
            boolean admin
    ) {
        Project project = getProject(projectId);
        requireProjectManager(project, actorId, admin);
        requireOpenProject(project);
        ProjectMilestone milestone = getMilestone(projectId, milestoneId);
        if (milestone.getStatus() != ProjectMilestoneStatus.PLANNED
                || command.status() != ProjectMilestoneStatus.ACHIEVED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cette transition d'étape est invalide.");
        }
        if (project.getStatus() != ProjectStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le projet doit être en cours avant de valider une étape."
            );
        }
        milestone.setStatus(ProjectMilestoneStatus.ACHIEVED);
        milestone.setAchievedAt(LocalDateTime.now());
        return ProjectMilestoneResponse.from(milestoneRepository.save(milestone));
    }

    @Transactional(readOnly = true)
    public ProjectProgressResponse getProgress(
            @NotNull @Positive Long projectId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager,
            boolean client,
            boolean technician
    ) {
        Project project = getProject(projectId);
        requireProjectReadAccess(project, actorId, admin, projectManager, client, technician);

        long cancelledTasks = taskRepository.countByProject_IdAndStatus(projectId, ProjectTaskStatus.CANCELLED);
        long totalTasks = taskRepository.countByProject_Id(projectId) - cancelledTasks;
        long completedTasks = taskRepository.countByProject_IdAndStatus(projectId, ProjectTaskStatus.COMPLETED);
        long totalMilestones = milestoneRepository.countByProject_Id(projectId);
        long achievedMilestones = milestoneRepository.countByProject_IdAndStatus(
                projectId,
                ProjectMilestoneStatus.ACHIEVED
        );
        long trackedItems = totalTasks + totalMilestones;
        int completionPercentage = trackedItems == 0
                ? 0
                : (int) Math.round((completedTasks + achievedMilestones) * 100.0 / trackedItems);
        return new ProjectProgressResponse(
                projectId,
                totalTasks,
                completedTasks,
                totalMilestones,
                achievedMilestones,
                completionPercentage
        );
    }

    @Transactional(readOnly = true)
    public void requireReadyToClose(Long projectId) {
        long openTasks = taskRepository.countByProject_IdAndStatusIn(
                projectId,
                List.of(ProjectTaskStatus.PLANNED, ProjectTaskStatus.IN_PROGRESS)
        );
        long plannedMilestones = milestoneRepository.countByProject_IdAndStatus(
                projectId,
                ProjectMilestoneStatus.PLANNED
        );
        if (openTasks > 0 || plannedMilestones > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Toutes les tâches actives et les étapes du projet doivent être terminées avant sa clôture."
            );
        }
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Projet introuvable."));
    }

    private ProjectTask getTask(Long projectId, Long taskId) {
        return taskRepository.findByIdAndProject_Id(taskId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tâche introuvable."));
    }

    private ProjectMilestone getMilestone(Long projectId, Long milestoneId) {
        return milestoneRepository.findByIdAndProject_Id(milestoneId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Étape introuvable."));
    }

    private void requireProjectManager(Project project, Long actorId, boolean admin) {
        if (!admin && !project.getProjectManagerId().equals(actorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce projet est géré par un autre chef de projet.");
        }
    }

    private void requireProjectReadAccess(
            Project project,
            Long actorId,
            boolean admin,
            boolean projectManager,
            boolean client,
            boolean technician
    ) {
        if (admin
                || (projectManager && project.getProjectManagerId().equals(actorId))
                || (client && project.getClientId().equals(actorId))
                || (technician && taskRepository.existsByProject_IdAndAssignedTechnicianId(
                        project.getId(),
                        actorId
                ))) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez pas accéder au planning de ce projet.");
    }

    private void authorizeTaskStatusChange(
            Project project,
            ProjectTask task,
            Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician,
            ProjectTaskStatus nextStatus
    ) {
        if (admin) {
            return;
        }
        if (projectManager) {
            requireProjectManager(project, actorId, false);
            return;
        }
        if (!technician || !actorId.equals(task.getAssignedTechnicianId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette tâche ne vous est pas assignée.");
        }
        if (nextStatus != ProjectTaskStatus.IN_PROGRESS && nextStatus != ProjectTaskStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Un technicien peut démarrer ou terminer sa tâche.");
        }
    }

    private void validateTaskDates(Project project, LocalDate plannedStartDate, LocalDate dueDate) {
        if (dueDate.isBefore(plannedStartDate)
                || plannedStartDate.isBefore(project.getPlannedStartDate())
                || dueDate.isAfter(project.getPlannedEndDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les dates de la tâche doivent respecter la période planifiée du projet."
            );
        }
    }

    private void validateMilestoneDate(Project project, LocalDate targetDate) {
        if (targetDate.isBefore(project.getPlannedStartDate())
                || targetDate.isAfter(project.getPlannedEndDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de l'étape doit respecter la période planifiée du projet."
            );
        }
    }

    private void validateTechnician(Long technicianId, String accessToken) {
        if (technicianId != null) {
            identityClient.requireTechnician(technicianId, accessToken);
        }
    }

    private void requireOpenProject(Project project) {
        if (project.getStatus() == ProjectStatus.COMPLETED || project.getStatus() == ProjectStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le planning d'un projet clôturé est verrouillé.");
        }
    }

    private boolean isAllowedTaskTransition(ProjectTaskStatus current, ProjectTaskStatus next) {
        return switch (current) {
            case PLANNED -> next == ProjectTaskStatus.IN_PROGRESS || next == ProjectTaskStatus.CANCELLED;
            case IN_PROGRESS -> next == ProjectTaskStatus.COMPLETED || next == ProjectTaskStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
