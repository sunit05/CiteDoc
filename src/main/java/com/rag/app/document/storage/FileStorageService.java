package com.rag.app.document.storage;

import com.rag.app.document.exception.InvalidDocumentException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileStorageService {

    private final UploadProperties uploadProperties;

    public FileStorageService(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    public String store(UUID documentId, MultipartFile file, String sanitizedFilename) {
        Path documentDir = Path.of(uploadProperties.dir(), documentId.toString()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(documentDir);
            Path target = documentDir.resolve(sanitizedFilename).normalize();
            if (!target.startsWith(documentDir)) {
                throw new InvalidDocumentException("Invalid filename");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return target.toString();
        } catch (IOException ex) {
            throw new InvalidDocumentException("Failed to store uploaded file");
        }
    }
}
