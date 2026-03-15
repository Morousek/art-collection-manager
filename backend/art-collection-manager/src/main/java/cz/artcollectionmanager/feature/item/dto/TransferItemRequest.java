package cz.artcollectionmanager.feature.item.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TransferItemRequest(
        @NotNull UUID targetCollectionId
) {}
