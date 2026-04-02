package cz.artcollectionmanager.feature.document.mapper;

import cz.artcollectionmanager.common.storage.StorageService;
import cz.artcollectionmanager.feature.document.dto.ItemDocumentResponse;
import cz.artcollectionmanager.feature.document.model.ItemDocument;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ItemDocumentMapper {

    private final StorageService storageService;

    public ItemDocumentResponse toResponse(ItemDocument document) {
        String fileUrl = storageService.generatePresignedUrl(
                document.getStorageKey(),
                storageService.getProps().getDocumentUrlExpiry()
        );
        return new ItemDocumentResponse(
                document.getId(),
                document.getTitle(),
                document.getFileName(),
                document.getMimeType(),
                document.getFileSize(),
                document.getNote(),
                fileUrl,
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }
}
