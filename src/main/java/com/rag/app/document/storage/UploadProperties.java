package com.rag.app.document.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Set;

@ConfigurationProperties(prefix = "app.upload")
public record UploadProperties(
        String dir,
        long maxFileSizeBytes,
        Set<String> allowedExtensions,
        Set<String> allowedContentTypes
) {
}
