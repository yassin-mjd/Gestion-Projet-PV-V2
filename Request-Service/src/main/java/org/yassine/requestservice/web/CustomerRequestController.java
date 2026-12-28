package org.yassine.requestservice.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.requestservice.enums.RequestStatus;
import org.yassine.requestservice.service.CustomerRequestService;
import org.yassine.requestservice.services.RequestDocumentService;
import org.yassine.requestservice.web.dto.CreateCustomerRequest;
import org.yassine.requestservice.web.dto.ChangeRequestStatusRequest;
import org.yassine.requestservice.web.dto.CustomerRequestResponse;
import org.yassine.requestservice.web.dto.AssignProjectManagerRequest;
import org.yassine.requestservice.web.dto.RequestStatusHistoryResponse;
import org.yassine.requestservice.web.dto.ScheduleSiteVisitRequest;
import org.yassine.requestservice.web.dto.TechnicalStudyRequest;
import org.yassine.requestservice.web.dto.RequestDocumentResponse;

import java.util.List;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/requests")
public class CustomerRequestController {

    private final CustomerRequestService customerRequestService;
    private final RequestDocumentService requestDocumentService;

    public CustomerRequestController(
            CustomerRequestService customerRequestService,
            RequestDocumentService requestDocumentService
    ) {
        this.customerRequestService = customerRequestService;
        this.requestDocumentService = requestDocumentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_REQUEST_CREATE')")
    public CustomerRequestResponse create(
            @Valid @RequestBody CreateCustomerRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return customerRequestService.create(JwtAccess.userId(jwt), command);
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('PERM_REQUEST_READ_ALL', 'PERM_REQUEST_READ_ASSIGNED', 'PERM_REQUEST_READ_OWN')")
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
    @PreAuthorize("hasAnyAuthority('PERM_REQUEST_READ_ALL', 'PERM_REQUEST_READ_ASSIGNED', 'PERM_REQUEST_READ_OWN')")
    public CustomerRequestResponse getById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        CustomerRequestResponse request = customerRequestService.findById(id);
        JwtAccess.requireRequestAccess(request, jwt);
        return request;
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("hasAnyAuthority('PERM_REQUEST_READ_ALL', 'PERM_REQUEST_READ_ASSIGNED', 'PERM_REQUEST_READ_OWN')")
    public List<RequestStatusHistoryResponse> getHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        CustomerRequestResponse request = customerRequestService.findById(id);
        JwtAccess.requireRequestAccess(request, jwt);
        return customerRequestService.findHistory(id);
    }

    @PatchMapping("/{id}/assignment")
    @PreAuthorize("hasAnyAuthority('PERM_REQUEST_ASSIGN', 'PERM_REQUEST_ASSIGN_SELF')")
    public CustomerRequestResponse assignProjectManager(
            @PathVariable Long id,
            @Valid @RequestBody AssignProjectManagerRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        JwtAccess.requireProjectManagerAssignment(command.projectManagerId(), jwt);
        return customerRequestService.assignProjectManager(
                id,
                command.projectManagerId(),
                JwtAccess.userId(jwt),
                jwt.getTokenValue(),
                command.note()
        );
    }

    @PutMapping("/{id}/technical-study")
    @PreAuthorize("hasAuthority('PERM_REQUEST_STUDY')")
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
    @PreAuthorize("hasAuthority('PERM_REQUEST_STUDY')")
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

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_REQUEST_DOCUMENTS')")
    public RequestDocumentResponse uploadDocument(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt
    ) {
        requireReadAccess(id, jwt);
        return requestDocumentService.upload(id, file, JwtAccess.userId(jwt));
    }

    @GetMapping("/{id}/documents")
    @PreAuthorize("hasAuthority('PERM_REQUEST_DOCUMENTS')")
    public List<RequestDocumentResponse> findDocuments(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        requireReadAccess(id, jwt);
        return requestDocumentService.findAll(id);
    }

    @GetMapping("/{id}/documents/{documentId}/content")
    @PreAuthorize("hasAuthority('PERM_REQUEST_DOCUMENTS')")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long id,
            @PathVariable Long documentId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        requireReadAccess(id, jwt);
        RequestDocumentService.RequestDocumentFile document =
                requestDocumentService.download(id, documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.contentType()))
                .contentLength(document.size())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(document.fileName(), StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(new FileSystemResource(document.path()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyAuthority('PERM_REQUEST_STATUS_MANAGE', 'PERM_REQUEST_CANCEL_OWN')")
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

    private CustomerRequestResponse requireReadAccess(Long id, Jwt jwt) {
        CustomerRequestResponse request = customerRequestService.findById(id);
        JwtAccess.requireRequestAccess(request, jwt);
        return request;
    }
}
