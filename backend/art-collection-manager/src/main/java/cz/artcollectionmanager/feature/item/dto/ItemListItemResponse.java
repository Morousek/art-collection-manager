package cz.artcollectionmanager.feature.item.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ItemListItemResponse(
        UUID id,
        String name,
        String inventoryNumber,
        LocalDateTime createdAt
) {}
