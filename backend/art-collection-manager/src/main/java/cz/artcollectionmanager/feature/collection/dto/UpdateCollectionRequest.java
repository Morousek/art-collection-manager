package cz.artcollectionmanager.feature.collection.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateCollectionRequest(
        @NotBlank String name,
        String description
) {}
