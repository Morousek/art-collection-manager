package cz.artcollectionmanager.feature.creator.dto;

import cz.artcollectionmanager.feature.creator.model.CreatorType;
import java.util.UUID;

/**
 * Lightweight creator representation for item views.
 */
public record CreatorSummary(
        UUID id,
        String name,
        CreatorType type
) {}
