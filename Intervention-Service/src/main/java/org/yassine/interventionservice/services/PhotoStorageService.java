package org.yassine.interventionservice.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
public class PhotoStorageService {

    private final Path storageRoot;

    public PhotoStorageService(
            @Value("${intervention.photo-storage-dir:./data/intervention-photos}")
            String storageDirectory
    ) {
        this.storageRoot = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    public String store(byte[] content, String extension) {
        String storedFileName = UUID.randomUUID() + extension;
        Path destination = resolve(storedFileName);
        try {
            Files.createDirectories(storageRoot);
            Files.write(destination, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return storedFileName;
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "La photo n'a pas pu être enregistrée.",
                    exception
            );
        }
    }

    public Path resolve(String storedFileName) {
        Path resolved = storageRoot.resolve(storedFileName).normalize();
        if (!resolved.startsWith(storageRoot)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nom de fichier photo invalide.");
        }
        return resolved;
    }

    public void delete(String storedFileName) {
        try {
            Files.deleteIfExists(resolve(storedFileName));
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "La photo temporaire n'a pas pu être supprimée.",
                    exception
            );
        }
    }
}
