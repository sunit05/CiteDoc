package com.rag.app.document;

import com.rag.app.document.dto.DocumentResponse;
import com.rag.app.document.exception.DocumentNotFoundException;
import com.rag.app.document.exception.GlobalExceptionHandler;
import com.rag.app.document.exception.InvalidDocumentException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DocumentController.class)
@Import(GlobalExceptionHandler.class)
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DocumentService documentService;

    @Test
    void upload_returnsCreatedWithProcessingStatus() throws Exception {
        UUID documentId = UUID.randomUUID();
        when(documentService.upload(any())).thenReturn(
                new DocumentResponse(documentId, DocumentStatus.PROCESSING)
        );

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "hello".getBytes()
        );

        mockMvc.perform(multipart("/documents").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentId").value(documentId.toString()))
                .andExpect(jsonPath("$.status").value("PROCESSING"));
    }

    @Test
    void upload_rejectsUnsupportedType() throws Exception {
        when(documentService.upload(any())).thenThrow(
                new InvalidDocumentException("Unsupported file type. Allowed: pdf, txt, md")
        );

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "image.png",
                "image/png",
                "png".getBytes()
        );

        mockMvc.perform(multipart("/documents").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unsupported file type. Allowed: pdf, txt, md"));
    }

    @Test
    void upload_rejectsOversizedFile() throws Exception {
        when(documentService.upload(any())).thenThrow(
                new InvalidDocumentException("File exceeds the maximum allowed size of 10MB")
        );

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "big.pdf",
                "application/pdf",
                "pdf".getBytes()
        );

        mockMvc.perform(multipart("/documents").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("File exceeds the maximum allowed size of 10MB"));
    }

    @Test
    void getStatus_returnsDocumentWhenFound() throws Exception {
        UUID documentId = UUID.randomUUID();
        when(documentService.getStatus(documentId)).thenReturn(
                new DocumentResponse(documentId, DocumentStatus.PROCESSING)
        );

        mockMvc.perform(get("/documents/{id}", documentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId.toString()))
                .andExpect(jsonPath("$.status").value("PROCESSING"));
    }

    @Test
    void getStatus_returnsNotFoundWhenMissing() throws Exception {
        UUID documentId = UUID.randomUUID();
        when(documentService.getStatus(documentId)).thenThrow(new DocumentNotFoundException(documentId));

        mockMvc.perform(get("/documents/{id}", documentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Document not found: " + documentId));
    }
}
