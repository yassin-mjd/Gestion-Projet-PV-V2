package org.yassine.requestservice.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class RequestDocumentStorageService {

    private final Path root;

    public RequestDocumentStorageService(@Value("${request.document-storage-dir}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    public String store(byte[] content, String extension) {
        String filename = UUID.randomUUID() + extension;
        Path destination = resolve(filename);
        try {
            Files.createDirectories(root);
            Files.write(destination, content);
            return filename;
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Le document n'a pas pu être enregistré.",
                    exception
            );
        }
    }

    public Path resolve(String filename) {
        Path path = root.resolve(filename).normalize();
        if (!path.startsWith(root)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nom de fichier invalide.");
        }
        return path;
    }

    public void delete(String filename) {
        try {
            Files.deleteIfExists(resolve(filename));
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Le document temporaire n'a pas pu être supprimé.",
                    exception
            );
        }
    }
}
