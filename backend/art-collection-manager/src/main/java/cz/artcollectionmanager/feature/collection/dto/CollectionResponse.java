package cz.artcollectionmanager.feature.collection.dto;

import cz.artcollectionmanager.feature.collection.model.CollectionType;

import java.time.LocalDateTime;
import java.util.UUID;

public record CollectionResponse(
        UUID id,
        String name,
        String description,
        CollectionType type,
        UUID parentId,
        String parentName,
        long childCount,
        long itemCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
