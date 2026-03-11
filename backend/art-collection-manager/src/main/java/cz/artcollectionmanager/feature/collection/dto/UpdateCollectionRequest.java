package cz.artcollectionmanager.feature.collection.dto;

import cz.artcollectionmanager.feature.collection.model.CollectionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateCollectionRequest(
        @NotBlank String name,
        String description,
        @NotNull CollectionType type
) {}
