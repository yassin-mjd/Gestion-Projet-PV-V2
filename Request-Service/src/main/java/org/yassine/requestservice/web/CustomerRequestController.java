package org.yassine.requestservice.web;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.service.CustomerRequestService;
import org.yassine.requestservice.web.dto.CreateCustomerRequest;
import org.yassine.requestservice.web.dto.ChangeRequestStatusRequest;
import org.yassine.requestservice.web.dto.CustomerRequestResponse;
import org.yassine.requestservice.web.dto.AssignProjectManagerRequest;
import org.yassine.requestservice.web.dto.RequestStatusHistoryResponse;
import org.yassine.requestservice.web.dto.ScheduleSiteVisitRequest;
import org.yassine.requestservice.web.dto.TechnicalStudyRequest;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
public class CustomerRequestController {

    private final CustomerRequestService customerRequestService;

    public CustomerRequestController(CustomerRequestService customerRequestService) {
        this.customerRequestService = customerRequestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CustomerRequestResponse create(
            @Valid @RequestBody CreateCustomerRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return customerRequestService.create(JwtAccess.userId(jwt), command);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'CLIENT')")
    public List<CustomerRequestResponse> findAll(
            @RequestParam(required = false) RequestStatus status,
            @AuthenticationPrincipal Jwt jwt
    ) {
        if (JwtAccess.isAdmin(jwt)) {
            return customerRequestService.findAll(status);
        }
        if (JwtAccess.isProjectManager(jwt)) {
            return customerRequestService.findForProjectManager(JwtAccess.userId(jwt), status);
        }
        return customerRequestService.findByClientId(JwtAccess.userId(jwt), status);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'CLIENT')")
    public CustomerRequestResponse getById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        CustomerRequestResponse request = customerRequestService.findById(id);
        JwtAccess.requireRequestAccess(request, jwt);
        return request;
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'CLIENT')")
    public List<RequestStatusHistoryResponse> getHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        CustomerRequestResponse request = customerRequestService.findById(id);
        JwtAccess.requireRequestAccess(request, jwt);
        return customerRequestService.findHistory(id);
    }

    @PatchMapping("/{id}/assignment")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomerRequestResponse assignProjectManager(
            @PathVariable Long id,
            @Valid @RequestBody AssignProjectManagerRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return customerRequestService.assignProjectManager(
                id,
                command.projectManagerId(),
                JwtAccess.userId(jwt),
                jwt.getTokenValue(),
                command.note()
        );
    }

    @PutMapping("/{id}/technical-study")
    @PreAuthorize("hasRole('PROJECT_MANAGER')")
    public CustomerRequestResponse saveTechnicalStudy(
            @PathVariable Long id,
            @Valid @RequestBody TechnicalStudyRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return customerRequestService.saveTechnicalStudy(
                id,
                JwtAccess.userId(jwt),
                command
        );
    }

    @PutMapping("/{id}/site-visit")
    @PreAuthorize("hasRole('PROJECT_MANAGER')")
    public CustomerRequestResponse scheduleSiteVisit(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleSiteVisitRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return customerRequestService.scheduleSiteVisit(
                id,
                JwtAccess.userId(jwt),
                command
        );
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'PROJECT_MANAGER', 'CLIENT')")
    public CustomerRequestResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody ChangeRequestStatusRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        if (!JwtAccess.isStaff(jwt)) {
            if (command.status() != RequestStatus.CANCELLED) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Le client peut seulement annuler sa demande."
                );
            }
            return customerRequestService.cancelByClient(
                    id,
                    JwtAccess.userId(jwt),
                    command.note()
            );
        }

        return customerRequestService.changeStatus(
                id,
                command.status(),
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                command.note()
        );
    }
}
