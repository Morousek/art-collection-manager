package cz.artcollectionmanager.feature.group.dto;

import java.time.Instant;
import java.util.UUID;

public record GroupResponse(
        UUID id,
        String name,
        String description,
        long itemCount,
        Instant createdAt,
        Instant updatedAt
) {}
