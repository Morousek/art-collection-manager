package cz.artcollectionmanager.feature.creator.dto;

import cz.artcollectionmanager.feature.creator.model.CreatorType;
import java.util.UUID;

public record CreatorSuggestResponse(
        UUID id,
        String name,
        CreatorType type
) {}
