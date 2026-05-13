package cz.artcollectionmanager.feature.item.mapper;

import cz.artcollectionmanager.feature.creator.dto.CreatorSummary;
import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;
import cz.artcollectionmanager.feature.creator.model.ItemCreator;
import cz.artcollectionmanager.feature.item.dto.ItemListItemResponse;
import cz.artcollectionmanager.feature.item.dto.ItemResponse;
import cz.artcollectionmanager.feature.item.dto.ItemSuggestResponse;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ItemMapper {

    private final ItemPhotoMapper itemPhotoMapper;

    public ItemResponse toResponse(Item item, List<ItemCreatorResponse> creators) {
        return new ItemResponse(
                item.getId(),
                item.getName(),
                item.getInventoryNumber(),
                item.getCollection().getId(),
                item.getCustomValues(),
                creators,
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    public List<ItemCreatorResponse> toItemCreatorResponses(List<ItemCreator> itemCreators) {
        return itemCreators.stream()
                .map(ic -> new ItemCreatorResponse(
                        ic.getCreator().getId(),
                        ic.getCreator().getName(),
                        ic.getCreator().getType(),
                        ic.getRole()
                ))
                .toList();
    }

    public ItemListItemResponse toListResponse(Item item,
                                                Map<UUID, ItemListItemResponse.MainPhotoSummary> mainPhotos,
                                                Map<UUID, List<CreatorSummary>> creators) {
        return new ItemListItemResponse(
                item.getId(),
                item.getName(),
                item.getInventoryNumber(),
                item.getCreatedAt(),
                item.getCollection().getId(),
                item.getCollection().getName(),
                mainPhotos.get(item.getId()),
                creators.getOrDefault(item.getId(), List.of())
        );
    }

    public ItemSuggestResponse toSuggestResponse(Item item, Map<UUID, ItemListItemResponse.MainPhotoSummary> photos) {
        ItemListItemResponse.MainPhotoSummary photo = photos.get(item.getId());
        String thumbnailUrl = photo != null ? photo.variants().get("thumb") : null;
        return new ItemSuggestResponse(
                item.getId(),
                item.getName(),
                item.getInventoryNumber(),
                item.getCollection().getName(),
                thumbnailUrl
        );
    }

    public Map<UUID, ItemListItemResponse.MainPhotoSummary> buildPhotoMap(List<ItemPhoto> photos) {
        return photos.stream().collect(Collectors.toMap(
                p -> p.getItem().getId(),
                p -> new ItemListItemResponse.MainPhotoSummary(p.getId(), itemPhotoMapper.toResponse(p).variants())
        ));
    }

    public Map<UUID, List<CreatorSummary>> buildCreatorMap(List<ItemCreator> itemCreators) {
        return itemCreators.stream().collect(Collectors.groupingBy(
                ic -> ic.getItem().getId(),
                Collectors.mapping(
                        ic -> new CreatorSummary(
                                ic.getCreator().getId(),
                                ic.getCreator().getName(),
                                ic.getCreator().getType()
                        ),
                        Collectors.toList()
                )
        ));
    }
}
