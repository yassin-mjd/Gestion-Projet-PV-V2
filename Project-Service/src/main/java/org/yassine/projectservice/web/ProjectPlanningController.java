package org.yassine.projectservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.projectservice.services.ProjectPlanningService;
import org.yassine.projectservice.web.dto.ChangeProjectMilestoneStatusRequest;
import org.yassine.projectservice.web.dto.ChangeProjectTaskStatusRequest;
import org.yassine.projectservice.web.dto.CreateProjectMilestoneRequest;
import org.yassine.projectservice.web.dto.CreateProjectTaskRequest;
import org.yassine.projectservice.web.dto.ProjectMilestoneResponse;
import org.yassine.projectservice.web.dto.ProjectProgressResponse;
import org.yassine.projectservice.web.dto.ProjectTaskResponse;
import org.yassine.projectservice.web.dto.UpdateProjectMilestoneRequest;
import org.yassine.projectservice.web.dto.UpdateProjectTaskRequest;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}")
public class ProjectPlanningController {

    private final ProjectPlanningService planningService;

    public ProjectPlanningController(ProjectPlanningService planningService) {
        this.planningService = planningService;
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public ProjectTaskResponse createTask(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateProjectTaskRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.createTask(
                projectId,
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                jwt.getTokenValue()
        );
    }

    @GetMapping("/tasks")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'CLIENT', 'TECHNICIAN')")
    public List<ProjectTaskResponse> findTasks(
            @PathVariable Long projectId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.findTasks(
                projectId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isClient(jwt),
                JwtAccess.isTechnician(jwt)
        );
    }

    @PutMapping("/tasks/{taskId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public ProjectTaskResponse updateTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateProjectTaskRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.updateTask(
                projectId,
                taskId,
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                jwt.getTokenValue()
        );
    }

    @PatchMapping("/tasks/{taskId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'TECHNICIAN')")
    public ProjectTaskResponse changeTaskStatus(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody ChangeProjectTaskStatusRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.changeTaskStatus(
                projectId,
                taskId,
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isTechnician(jwt)
        );
    }

    @PostMapping("/milestones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public ProjectMilestoneResponse createMilestone(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateProjectMilestoneRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.createMilestone(
                projectId,
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt)
        );
    }

    @GetMapping("/milestones")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'CLIENT', 'TECHNICIAN')")
    public List<ProjectMilestoneResponse> findMilestones(
            @PathVariable Long projectId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.findMilestones(
                projectId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isClient(jwt),
                JwtAccess.isTechnician(jwt)
        );
    }

    @PutMapping("/milestones/{milestoneId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public ProjectMilestoneResponse updateMilestone(
            @PathVariable Long projectId,
            @PathVariable Long milestoneId,
            @Valid @RequestBody UpdateProjectMilestoneRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.updateMilestone(
                projectId,
                milestoneId,
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt)
        );
    }

    @PatchMapping("/milestones/{milestoneId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER')")
    public ProjectMilestoneResponse changeMilestoneStatus(
            @PathVariable Long projectId,
            @PathVariable Long milestoneId,
            @Valid @RequestBody ChangeProjectMilestoneStatusRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.changeMilestoneStatus(
                projectId,
                milestoneId,
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt)
        );
    }

    @GetMapping("/progress")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'CLIENT', 'TECHNICIAN')")
    public ProjectProgressResponse getProgress(
            @PathVariable Long projectId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return planningService.getProgress(
                projectId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isClient(jwt),
                JwtAccess.isTechnician(jwt)
        );
    }
}
