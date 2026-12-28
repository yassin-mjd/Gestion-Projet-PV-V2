package org.yassine.interventionservice.web;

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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.interventionservice.enums.InterventionStatus;
import org.yassine.interventionservice.services.InterventionService;
import org.yassine.interventionservice.services.InterventionPhotoService;
import org.yassine.interventionservice.web.dto.ChangeInterventionStatusRequest;
import org.yassine.interventionservice.web.dto.CreateInterventionRequest;
import org.yassine.interventionservice.web.dto.InterventionResponse;
import org.yassine.interventionservice.web.dto.InterventionPhotoResponse;
import org.yassine.interventionservice.web.dto.UpdateInterventionRequest;

import java.util.List;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/interventions")
public class InterventionController {

    private final InterventionService interventionService;
    private final InterventionPhotoService interventionPhotoService;

    public InterventionController(
            InterventionService interventionService,
            InterventionPhotoService interventionPhotoService
    ) {
        this.interventionService = interventionService;
        this.interventionPhotoService = interventionPhotoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_INTERVENTION_CREATE')")
    public InterventionResponse create(
            @Valid @RequestBody CreateInterventionRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return interventionService.create(
                command,
                JwtAccess.userId(jwt),
                jwt.getTokenValue()
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('PERM_INTERVENTION_READ_ALL', 'PERM_INTERVENTION_READ_ASSIGNED')")
    public List<InterventionResponse> findAll(
            @RequestParam(required = false) InterventionStatus status,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return interventionService.findAll(
                status,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isTechnician(jwt)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('PERM_INTERVENTION_READ_ALL', 'PERM_INTERVENTION_READ_ASSIGNED')")
    public InterventionResponse findById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        InterventionResponse intervention = interventionService.findById(id);
        requireReadAccess(intervention, jwt);
        return intervention;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PERM_INTERVENTION_UPDATE')")
    public InterventionResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateInterventionRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return interventionService.update(
                id,
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                jwt.getTokenValue()
        );
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('PERM_INTERVENTION_STATUS_UPDATE')")
    public InterventionResponse changeStatus(
            @PathVariable Long id,
            @Valid @RequestBody ChangeInterventionStatusRequest command,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return interventionService.changeStatus(
                id,
                command,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isTechnician(jwt),
                jwt.getTokenValue()
        );
    }

    @PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERM_INTERVENTION_PHOTO_UPLOAD')")
    public InterventionPhotoResponse uploadPhoto(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return interventionPhotoService.upload(
                id,
                file,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isTechnician(jwt)
        );
    }

    @GetMapping("/{id}/photos")
    @PreAuthorize("hasAnyAuthority('PERM_INTERVENTION_READ_ALL', 'PERM_INTERVENTION_READ_ASSIGNED')")
    public List<InterventionPhotoResponse> findPhotos(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return interventionPhotoService.findAll(
                id,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isTechnician(jwt)
        );
    }

    @GetMapping("/{id}/photos/{photoId}/content")
    @PreAuthorize("hasAnyAuthority('PERM_INTERVENTION_READ_ALL', 'PERM_INTERVENTION_READ_ASSIGNED')")
    public ResponseEntity<Resource> downloadPhoto(
            @PathVariable Long id,
            @PathVariable Long photoId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        InterventionPhotoService.PhotoFile photo = interventionPhotoService.download(
                id,
                photoId,
                JwtAccess.userId(jwt),
                JwtAccess.isAdmin(jwt),
                JwtAccess.isProjectManager(jwt),
                JwtAccess.isTechnician(jwt)
        );
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .contentLength(photo.size())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(photo.fileName(), StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(new FileSystemResource(photo.path()));
    }

    private void requireReadAccess(InterventionResponse intervention, Jwt jwt) {
        Long userId = JwtAccess.userId(jwt);
        if (JwtAccess.isAdmin(jwt)
                || (JwtAccess.isProjectManager(jwt)
                && userId.equals(intervention.projectManagerId()))
                || (JwtAccess.isTechnician(jwt)
                && userId.equals(intervention.assignedTechnicianId()))) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne pouvez pas accéder à cette intervention.");
    }
}
