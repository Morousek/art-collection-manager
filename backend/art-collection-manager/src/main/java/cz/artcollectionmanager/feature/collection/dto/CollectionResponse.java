package cz.artcollectionmanager.feature.collection.dto;

import cz.artcollectionmanager.feature.collection.model.CollectionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Represents a collection with aggregated counts.")
public record CollectionResponse(
        @Schema(description = "Unique identifier of the collection.")
        UUID id,

        @Schema(description = "Display name of the collection.")
        String name,

        @Schema(description = "Optional description of the collection.")
        String description,

        @Schema(description = "Type of the collection.")
        CollectionType type,

        @Schema(description = "ID of the direct parent collection. Null for root collections.")
        UUID parentId,

        @Schema(description = "Name of the direct parent collection. Null for root collections.")
        String parentName,

        @Schema(description = "ID of the top-level ancestor in the hierarchy. Equal to id for root collections.")
        UUID rootCollectionId,

        @Schema(description = "Number of direct subcollections (non-recursive).")
        long childCount,

        @Schema(description = "Total number of items in this collection and all its descendant subcollections (recursive).")
        long itemCount,

        @Schema(description = "Timestamp when the collection was created.")
        LocalDateTime createdAt,

        @Schema(description = "Timestamp of the last update.")
        LocalDateTime updatedAt
) {}
