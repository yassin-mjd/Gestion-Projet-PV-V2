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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.projectservice.services.ProjectService;
import org.yassine.projectservice.web.dto.ChangeProjectStatusRequest;
import org.yassine.projectservice.web.dto.CreateProjectRequest;
import org.yassine.projectservice.web.dto.ProjectResponse;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_PROJECT_CREATE')")
    public ProjectResponse create(
            @Valid @RequestBody CreateProjectRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return projectService.createFromAcceptedQuote(
                command,
                JwtAccess.userId(jwt),
                jwt.getTokenValue()
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('PERM_PROJECT_READ_ALL', 'PERM_PROJECT_READ_ASSIGNED', 'PERM_PROJECT_READ_OWN')")
    public List<ProjectResponse> findAll(@AuthenticationPrincipal Jwt jwt) {
        if (JwtAccess.isAdmin(jwt)) {
            return projectService.findAll();
        }
        if (JwtAccess.isProjectManager(jwt)) {
            return projectService.findByProjectManagerId(JwtAccess.userId(jwt));
        }
        return projectService.findByClientId(JwtAccess.userId(jwt));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('PERM_PROJECT_READ_ALL', 'PERM_PROJECT_READ_ASSIGNED', 'PERM_PROJECT_READ_OWN')")
    public ProjectResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ProjectResponse project = projectService.findById(id);
        JwtAccess.requireProjectAccess(project, jwt);
        return project;
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyAuthority('PERM_PROJECT_CLOSE', 'PERM_PROJECT_PLAN')")
    public ProjectResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody ChangeProjectStatusRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return projectService.changeStatus(
                id,
                command.status(),
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt)
        );
    }
}
