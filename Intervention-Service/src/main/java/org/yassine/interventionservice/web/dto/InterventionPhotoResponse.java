package org.yassine.interventionservice.web.dto;

import org.yassine.interventionservice.entities.InterventionPhoto;

import java.time.LocalDateTime;

public record InterventionPhotoResponse(
        Long id,
        Long interventionId,
        String fileName,
        String contentType,
        long size,
        Long uploadedById,
        LocalDateTime createdAt,
        String downloadUrl
) {
    public static InterventionPhotoResponse from(InterventionPhoto photo) {
        Long interventionId = photo.getIntervention().getId();
        return new InterventionPhotoResponse(
                photo.getId(),
                interventionId,
                photo.getOriginalFileName(),
                photo.getContentType(),
                photo.getSize(),
                photo.getUploadedById(),
                photo.getCreatedAt(),
                "/api/interventions/" + interventionId + "/photos/" + photo.getId() + "/content"
        );
    }
}
