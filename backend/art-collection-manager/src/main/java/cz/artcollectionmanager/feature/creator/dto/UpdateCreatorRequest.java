package cz.artcollectionmanager.feature.creator.dto;

import cz.artcollectionmanager.feature.creator.model.CreatorType;
import jakarta.validation.constraints.NotNull;

public record UpdateCreatorRequest(
        @NotNull CreatorType type,
        String firstName,
        String lastName,
        String name,
        Integer yearFrom,
        Integer yearTo,
        String country,
        String biography
) {}
