package cz.artcollectionmanager.feature.creator.dto;

import cz.artcollectionmanager.feature.creator.model.CreatorType;

import java.util.UUID;

public record ItemCreatorResponse(
        UUID creatorId,
        String name,
        CreatorType type,
        String role
) {}
