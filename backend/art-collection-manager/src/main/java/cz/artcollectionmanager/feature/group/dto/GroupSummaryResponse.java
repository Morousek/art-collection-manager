package cz.artcollectionmanager.feature.group.dto;

import java.util.UUID;

public record GroupSummaryResponse(
        UUID id,
        String name
) {}
