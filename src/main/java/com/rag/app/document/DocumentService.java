package com.rag.app.document;

import com.rag.app.document.dto.DocumentResponse;
import com.rag.app.document.exception.DocumentNotFoundException;
import com.rag.app.document.exception.InvalidDocumentException;
import com.rag.app.document.storage.FileStorageService;
import com.rag.app.document.storage.UploadProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final FileStorageService fileStorageService;
    private final UploadProperties uploadProperties;

    public DocumentService(
            DocumentRepository documentRepository,
            FileStorageService fileStorageService,
            UploadProperties uploadProperties
    ) {
        this.documentRepository = documentRepository;
        this.fileStorageService = fileStorageService;
        this.uploadProperties = uploadProperties;
    }

    @Transactional
    public DocumentResponse upload(MultipartFile file) {
        validate(file);

        UUID documentId = UUID.randomUUID();
        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename()
        );
        String sanitizedFilename = sanitizeFilename(originalFilename);
        String storedPath = fileStorageService.store(documentId, file, sanitizedFilename);

        DocumentEntity entity = new DocumentEntity(
                documentId,
                originalFilename,
                file.getContentType() == null ? "application/octet-stream" : file.getContentType(),
                storedPath,
                DocumentStatus.PROCESSING,
                Instant.now()
        );
        documentRepository.save(entity);

        return new DocumentResponse(entity.getId(), entity.getStatus());
    }

    @Transactional(readOnly = true)
    public DocumentResponse getStatus(UUID id) {
        DocumentEntity entity = documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException(id));
        return new DocumentResponse(entity.getId(), entity.getStatus());
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidDocumentException("File must not be empty");
        }
        if (file.getSize() > uploadProperties.maxFileSizeBytes()) {
            throw new InvalidDocumentException("File exceeds the maximum allowed size of 10MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (!StringUtils.hasText(originalFilename)) {
            throw new InvalidDocumentException("Filename is required");
        }

        String extension = extensionOf(originalFilename);
        Set<String> allowedExtensions = uploadProperties.allowedExtensions();
        if (allowedExtensions == null || !allowedExtensions.contains(extension)) {
            throw new InvalidDocumentException("Unsupported file type. Allowed: pdf, txt, md");
        }

        String contentType = file.getContentType();
        Set<String> allowedContentTypes = uploadProperties.allowedContentTypes();
        if (contentType == null
                || allowedContentTypes == null
                || allowedContentTypes.stream().noneMatch(allowed -> allowed.equalsIgnoreCase(contentType))) {
            throw new InvalidDocumentException("Unsupported content type. Allowed: PDF, TXT, Markdown");
        }
    }

    private static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String sanitizeFilename(String filename) {
        String cleaned = filename.replace("\\", "/");
        int slash = cleaned.lastIndexOf('/');
        if (slash >= 0) {
            cleaned = cleaned.substring(slash + 1);
        }
        cleaned = cleaned.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!StringUtils.hasText(cleaned) || cleaned.equals(".") || cleaned.equals("..")) {
            throw new InvalidDocumentException("Invalid filename");
        }
        return cleaned;
    }
}
