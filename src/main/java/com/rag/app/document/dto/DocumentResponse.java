package com.rag.app.document.dto;

import com.rag.app.document.DocumentStatus;

import java.util.UUID;

public record DocumentResponse(UUID documentId, DocumentStatus status) {
}
