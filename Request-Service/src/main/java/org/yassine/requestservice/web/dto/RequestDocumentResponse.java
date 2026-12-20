package org.yassine.requestservice.web.dto;

import org.yassine.requestservice.entities.RequestDocument;

import java.time.LocalDateTime;

public record RequestDocumentResponse(
        Long id,
        Long requestId,
        String fileName,
        String contentType,
        long size,
        Long uploadedById,
        LocalDateTime createdAt,
        String downloadUrl
) {
    public static RequestDocumentResponse from(RequestDocument document) {
        Long requestId = document.getRequest().getId();
        return new RequestDocumentResponse(
                document.getId(),
                requestId,
                document.getOriginalFileName(),
                document.getContentType(),
                document.getSize(),
                document.getUploadedById(),
                document.getCreatedAt(),
                "/api/requests/" + requestId + "/documents/" + document.getId() + "/content"
        );
    }
}
