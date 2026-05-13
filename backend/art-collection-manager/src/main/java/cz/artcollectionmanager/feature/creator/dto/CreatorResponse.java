package cz.artcollectionmanager.feature.creator.dto;

import cz.artcollectionmanager.feature.creator.model.CreatorType;
import java.time.Instant;
import java.util.UUID;

public record CreatorResponse(
        UUID id,
        CreatorType type,
        String firstName,
        String lastName,
        String name,
        Integer yearFrom,
        Integer yearTo,
        String country,
        String biography,
        Instant createdAt,
        Instant updatedAt
) {}
