package cz.artcollectionmanager.feature.item.dto;

import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ItemResponse(
        UUID id,
        String name,
        String inventoryNumber,
        UUID collectionId,
        Map<String, Object> customValues,
        List<ItemCreatorResponse> creators,
        Instant createdAt,
        Instant updatedAt
) {}
