package cz.artcollectionmanager.feature.item.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ItemResponse(
        UUID id,
        String name,
        String inventoryNumber,
        UUID collectionId,
        Map<String, Object> customValues,
        Instant createdAt,
        Instant updatedAt
) {}
