package cz.artcollectionmanager.feature.group.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddItemToGroupRequest(
        @NotNull UUID itemId
) {}
