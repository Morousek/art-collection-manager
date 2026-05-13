package cz.artcollectionmanager.feature.item.dto;

import java.util.UUID;

public record ItemSuggestResponse(
        UUID id,
        String name,
        String inventoryNumber,
        String collectionName,
        String thumbnailUrl
) {}
