package cz.artcollectionmanager.feature.collection.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ReorderAttributesRequest(
        @NotNull List<Item> items
) {
    public record Item(
            @NotNull UUID id,
            int position
    ) {}
}
