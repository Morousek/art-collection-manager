package cz.artcollectionmanager.feature.creator.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddItemCreatorRequest(
        @NotNull UUID creatorId,
        String role
) {}
