package cz.artcollectionmanager.feature.creator.dto;

import cz.artcollectionmanager.feature.creator.model.CreatorType;
import jakarta.validation.constraints.NotNull;

/**
 * Request for creating a new creator.
 * For INDIVIDUAL type, lastName is expected to be filled.
 * For ORGANIZATION type, name is expected to be filled.
 * Logic for joining names into the 'name' field is handled in the service layer.
 */
public record CreateCreatorRequest(
        @NotNull CreatorType type,
        String firstName,
        String lastName,
        String name,
        Integer yearFrom,
        Integer yearTo,
        String country,
        String biography
) {}
