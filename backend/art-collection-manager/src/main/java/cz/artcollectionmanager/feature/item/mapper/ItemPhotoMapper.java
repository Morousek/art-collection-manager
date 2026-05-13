package cz.artcollectionmanager.feature.item.mapper;

import cz.artcollectionmanager.common.storage.StorageService;
import cz.artcollectionmanager.feature.item.dto.ItemPhotoResponse;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import cz.artcollectionmanager.feature.item.model.PhotoVariant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ItemPhotoMapper {

    private final StorageService storageService;

    public ItemPhotoResponse toResponse(ItemPhoto photo) {
        String base = photo.getStorageKey();
        var expiry = storageService.getProps().getPhotoUrlExpiry();

        Map<String, String> urls = new LinkedHashMap<>();
        urls.put("original", storageService.generatePresignedUrl(base + "/original", expiry));
        for (PhotoVariant v : PhotoVariant.values()) {
            urls.put(v.getKey(), storageService.generatePresignedUrl(
                    base + "/variants/" + v.getKey(), expiry));
        }

        return new ItemPhotoResponse(
                photo.getId(),
                photo.getOriginalName(),
                photo.getContentType(),
                photo.getSizeBytes(),
                photo.getPosition(),
                urls
        );
    }
}
