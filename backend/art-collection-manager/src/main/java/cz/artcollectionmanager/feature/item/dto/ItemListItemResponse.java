package cz.artcollectionmanager.feature.item.dto;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

public record ItemListItemResponse(
        UUID id,
        String name,
        String inventoryNumber,
        LocalDateTime createdAt,
        UUID collectionId,
        String collectionName,
        MainPhotoSummary mainPhoto
) {
    /**
     * Minimal photo representation for list views.
     * Contains all variant URLs so the frontend can choose the appropriate size
     * (e.g. "thumb" for table rows, "md" for hover previews).
     */
    public record MainPhotoSummary(
            UUID id,
            Map<String, String> variants
    ) {}
}
