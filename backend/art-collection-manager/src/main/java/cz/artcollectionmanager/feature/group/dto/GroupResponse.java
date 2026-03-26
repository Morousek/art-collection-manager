package cz.artcollectionmanager.feature.group.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record GroupResponse(
        UUID id,
        String name,
        String description,
        long itemCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
