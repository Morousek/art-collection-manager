package cz.artcollectionmanager.feature.collection.dto;

import cz.artcollectionmanager.feature.collection.model.CollectionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateCollectionRequest(
        @NotBlank String name,
        String description,
        @NotNull CollectionType type,
        UUID parentId
) {}
