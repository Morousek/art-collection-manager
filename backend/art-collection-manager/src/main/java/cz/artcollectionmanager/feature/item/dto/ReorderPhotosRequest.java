package cz.artcollectionmanager.feature.item.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Ordered list of photo IDs representing the desired display order.
 * The service assigns position 0, 1, 2, ... to photos in this order.
 */
public record ReorderPhotosRequest(
        @NotNull List<UUID> photoIds
) {}
