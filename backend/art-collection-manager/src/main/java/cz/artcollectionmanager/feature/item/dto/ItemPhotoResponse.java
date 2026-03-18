package cz.artcollectionmanager.feature.item.dto;

import java.util.Map;
import java.util.UUID;

public record ItemPhotoResponse(
        UUID id,
        String originalName,
        String contentType,
        long sizeBytes,
        int position,
        Map<String, String> variants
) {}
