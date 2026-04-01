package cz.artcollectionmanager.feature.item.mapper;

import cz.artcollectionmanager.feature.item.dto.ItemPhotoResponse;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import org.springframework.stereotype.Component;

@Component
public class ItemPhotoMapper {

    public ItemPhotoResponse toResponse(ItemPhoto photo) {
        return new ItemPhotoResponse(
                photo.getId(),
                photo.getOriginalName(),
                photo.getContentType(),
                photo.getSizeBytes(),
                photo.getPosition(),
                photo.getVariants()
        );
    }
}
