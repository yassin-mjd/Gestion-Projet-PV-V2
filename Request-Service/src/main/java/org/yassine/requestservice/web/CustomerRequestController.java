package org.yassine.requestservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.service.CustomerRequestService;
import org.yassine.requestservice.web.dto.CreateCustomerRequest;
import org.yassine.requestservice.web.dto.CustomerRequestResponse;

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
        if (JwtAccess.isStaff(jwt)) {
            return customerRequestService.findAll(status);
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
        JwtAccess.requireClientOwnership(request.clientId(), jwt);
        return request;
    }
}
