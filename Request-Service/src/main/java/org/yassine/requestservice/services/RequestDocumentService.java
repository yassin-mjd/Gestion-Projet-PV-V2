package org.yassine.requestservice.services;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.yassine.requestservice.entities.CustomerRequest;
import org.yassine.requestservice.entities.RequestDocument;
import org.yassine.requestservice.repositories.CustomerRequestRepository;
import org.yassine.requestservice.repositories.RequestDocumentRepository;
import org.yassine.requestservice.web.dto.RequestDocumentResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Service
public class RequestDocumentService {

    private static final long MAX_DOCUMENT_SIZE = 10L * 1024 * 1024;

    private final CustomerRequestRepository requestRepository;
    private final RequestDocumentRepository documentRepository;
    private final RequestDocumentStorageService storage;

    public RequestDocumentService(
            CustomerRequestRepository requestRepository,
            RequestDocumentRepository documentRepository,
            RequestDocumentStorageService storage
    ) {
        this.requestRepository = requestRepository;
        this.documentRepository = documentRepository;
        this.storage = storage;
    }

    @Transactional
    public RequestDocumentResponse upload(
            @NotNull @Positive Long requestId,
            @NotNull MultipartFile file,
            @NotNull @Positive Long actorId
    ) {
        CustomerRequest request = getRequest(requestId);
        byte[] content = readAndValidate(file);
        String contentType = normalizeContentType(file.getContentType());
        String storedFileName = storage.store(content, extensionFor(contentType));
        try {
            RequestDocument document = new RequestDocument();
            document.setRequest(request);
            document.setStoredFileName(storedFileName);
            document.setOriginalFileName(safeOriginalFileName(file.getOriginalFilename()));
            document.setContentType(contentType);
            document.setSize(content.length);
            document.setUploadedById(actorId);
            return RequestDocumentResponse.from(documentRepository.saveAndFlush(document));
        } catch (RuntimeException exception) {
            try {
                storage.delete(storedFileName);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<RequestDocumentResponse> findAll(@NotNull @Positive Long requestId) {
        getRequest(requestId);
        return documentRepository.findAllByRequest_IdOrderByCreatedAtAsc(requestId)
                .stream()
                .map(RequestDocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RequestDocumentFile download(
            @NotNull @Positive Long requestId,
            @NotNull @Positive Long documentId
    ) {
        getRequest(requestId);
        RequestDocument document = documentRepository.findByIdAndRequest_Id(documentId, requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document introuvable."));
        Path path = storage.resolve(document.getStoredFileName());
        if (!Files.isRegularFile(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier document introuvable.");
        }
        return new RequestDocumentFile(
                path,
                document.getOriginalFileName(),
                document.getContentType(),
                document.getSize()
        );
    }

    private CustomerRequest getRequest(Long requestId) {
        return requestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable."
                ));
    }

    private byte[] readAndValidate(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_DOCUMENT_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le document doit contenir entre 1 octet et 10 Mo."
            );
        }
        String contentType = normalizeContentType(file.getContentType());
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le document n'a pas pu être lu.", exception);
        }
        if (!hasValidSignature(content, contentType)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seuls les documents PDF, JPEG et PNG sont acceptés."
            );
        }
        return content;
    }

    private boolean hasValidSignature(byte[] content, String contentType) {
        return switch (contentType) {
            case "application/pdf" -> content.length >= 5
                    && content[0] == '%'
                    && content[1] == 'P'
                    && content[2] == 'D'
                    && content[3] == 'F'
                    && content[4] == '-';
            case "image/jpeg" -> content.length >= 3
                    && (content[0] & 0xFF) == 0xFF
                    && (content[1] & 0xFF) == 0xD8
                    && (content[2] & 0xFF) == 0xFF;
            case "image/png" -> content.length >= 8
                    && (content[0] & 0xFF) == 0x89
                    && content[1] == 'P' && content[2] == 'N' && content[3] == 'G'
                    && (content[4] & 0xFF) == 0x0D
                    && (content[5] & 0xFF) == 0x0A
                    && (content[6] & 0xFF) == 0x1A
                    && (content[7] & 0xFF) == 0x0A;
            default -> false;
        };
    }

    private String normalizeContentType(String contentType) {
        return contentType == null
                ? ""
                : contentType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
    }

    private String extensionFor(String contentType) {
        return switch (contentType) {
            case "application/pdf" -> ".pdf";
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Seuls les documents PDF, JPEG et PNG sont acceptés."
            );
        };
    }

    private String safeOriginalFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "document";
        }
        String normalized = fileName.replace('\\', '/');
        normalized = normalized.substring(normalized.lastIndexOf('/') + 1).trim();
        if (normalized.isEmpty()) {
            return "document";
        }
        return normalized.length() <= 255 ? normalized : normalized.substring(0, 255);
    }

    public record RequestDocumentFile(Path path, String fileName, String contentType, long size) {
    }
}
