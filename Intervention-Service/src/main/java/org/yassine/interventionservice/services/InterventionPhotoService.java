package org.yassine.interventionservice.services;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.interventionservice.entities.Intervention;
import org.yassine.interventionservice.entities.InterventionPhoto;
import org.yassine.interventionservice.enums.InterventionStatus;
import org.yassine.interventionservice.repositories.InterventionPhotoRepository;
import org.yassine.interventionservice.repositories.InterventionRepository;
import org.yassine.interventionservice.web.dto.InterventionPhotoResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Service
public class InterventionPhotoService {

    private static final long MAX_PHOTO_SIZE = 10L * 1024 * 1024;

    private final InterventionRepository interventionRepository;
    private final InterventionPhotoRepository photoRepository;
    private final PhotoStorageService photoStorage;

    public InterventionPhotoService(
            InterventionRepository interventionRepository,
            InterventionPhotoRepository photoRepository,
            PhotoStorageService photoStorage
    ) {
        this.interventionRepository = interventionRepository;
        this.photoRepository = photoRepository;
        this.photoStorage = photoStorage;
    }

    @Transactional
    public InterventionPhotoResponse upload(
            @NotNull @Positive Long interventionId,
            @NotNull MultipartFile file,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician
    ) {
        Intervention intervention = getIntervention(interventionId);
        requireReadAccess(intervention, actorId, admin, projectManager, technician);
        if (intervention.getStatus() == InterventionStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Une photo ne peut pas être ajoutée à une intervention annulée."
            );
        }

        byte[] content = readAndValidate(file);
        String contentType = normalizeContentType(file.getContentType());
        String extension = extensionFor(contentType);
        String storedFileName = photoStorage.store(content, extension);

        try {
            InterventionPhoto photo = new InterventionPhoto();
            photo.setIntervention(intervention);
            photo.setStoredFileName(storedFileName);
            photo.setOriginalFileName(safeOriginalFileName(file.getOriginalFilename()));
            photo.setContentType(contentType);
            photo.setSize(content.length);
            photo.setUploadedById(actorId);
            return InterventionPhotoResponse.from(photoRepository.saveAndFlush(photo));
        } catch (RuntimeException exception) {
            try {
                photoStorage.delete(storedFileName);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<InterventionPhotoResponse> findAll(
            @NotNull @Positive Long interventionId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician
    ) {
        Intervention intervention = getIntervention(interventionId);
        requireReadAccess(intervention, actorId, admin, projectManager, technician);
        return photoRepository.findAllByIntervention_IdOrderByCreatedAtAsc(interventionId)
                .stream()
                .map(InterventionPhotoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PhotoFile download(
            @NotNull @Positive Long interventionId,
            @NotNull @Positive Long photoId,
            @NotNull @Positive Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician
    ) {
        Intervention intervention = getIntervention(interventionId);
        requireReadAccess(intervention, actorId, admin, projectManager, technician);
        InterventionPhoto photo = photoRepository.findByIdAndIntervention_Id(photoId, interventionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Photo introuvable."));

        Path path = photoStorage.resolve(photo.getStoredFileName());
        if (!Files.isRegularFile(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier photo introuvable.");
        }
        return new PhotoFile(
                path,
                photo.getOriginalFileName(),
                photo.getContentType(),
                photo.getSize()
        );
    }

    private Intervention getIntervention(Long interventionId) {
        return interventionRepository.findById(interventionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Intervention introuvable."
                ));
    }

    private void requireReadAccess(
            Intervention intervention,
            Long actorId,
            boolean admin,
            boolean projectManager,
            boolean technician
    ) {
        if (admin
                || (projectManager && actorId.equals(intervention.getProjectManagerId()))
                || (technician && actorId.equals(intervention.getAssignedTechnicianId()))) {
            return;
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Vous ne pouvez pas accéder aux photos de cette intervention."
        );
    }

    private byte[] readAndValidate(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_PHOTO_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La photo doit contenir entre 1 octet et 10 Mo."
            );
        }

        String contentType = normalizeContentType(file.getContentType());
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La photo n'a pas pu être lue.", exception);
        }
        if (!hasValidSignature(content, contentType)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seules les photos JPEG, PNG et WebP sont acceptées."
            );
        }
        return content;
    }

    private String normalizeContentType(String contentType) {
        return contentType == null ? "" : contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
    }

    private boolean hasValidSignature(byte[] content, String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> content.length >= 3
                    && (content[0] & 0xFF) == 0xFF
                    && (content[1] & 0xFF) == 0xD8
                    && (content[2] & 0xFF) == 0xFF;
            case "image/png" -> content.length >= 8
                    && (content[0] & 0xFF) == 0x89
                    && content[1] == 'P'
                    && content[2] == 'N'
                    && content[3] == 'G'
                    && (content[4] & 0xFF) == 0x0D
                    && (content[5] & 0xFF) == 0x0A
                    && (content[6] & 0xFF) == 0x1A
                    && (content[7] & 0xFF) == 0x0A;
            case "image/webp" -> content.length >= 12
                    && content[0] == 'R' && content[1] == 'I'
                    && content[2] == 'F' && content[3] == 'F'
                    && content[8] == 'W' && content[9] == 'E'
                    && content[10] == 'B' && content[11] == 'P';
            default -> false;
        };
    }

    private String extensionFor(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seules les photos JPEG, PNG et WebP sont acceptées."
            );
        };
    }

    private String safeOriginalFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "photo";
        }
        String normalized = fileName.replace('\\', '/');
        normalized = normalized.substring(normalized.lastIndexOf('/') + 1).trim();
        if (normalized.isEmpty()) {
            return "photo";
        }
        return normalized.length() <= 255 ? normalized : normalized.substring(0, 255);
    }

    public record PhotoFile(Path path, String fileName, String contentType, long size) {
    }
}
