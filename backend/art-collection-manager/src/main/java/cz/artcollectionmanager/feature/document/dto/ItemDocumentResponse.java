package cz.artcollectionmanager.feature.document.dto;

import java.time.Instant;
import java.util.UUID;

public record ItemDocumentResponse(
        UUID id,
        String title,
        String fileName,
        String mimeType,
        long fileSize,
        String note,
        String fileUrl,
        Instant createdAt,
        Instant updatedAt
) {}
