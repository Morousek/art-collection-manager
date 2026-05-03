package cz.artcollectionmanager.feature.item.mapper;

import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.creator.dto.CreatorSummary;
import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;
import cz.artcollectionmanager.feature.creator.model.Creator;
import cz.artcollectionmanager.feature.creator.model.CreatorType;
import cz.artcollectionmanager.feature.creator.model.ItemCreator;
import cz.artcollectionmanager.feature.creator.model.ItemCreatorId;
import cz.artcollectionmanager.feature.item.dto.ItemListItemResponse;
import cz.artcollectionmanager.feature.item.dto.ItemPhotoResponse;
import cz.artcollectionmanager.feature.item.dto.ItemResponse;
import cz.artcollectionmanager.feature.item.dto.ItemSuggestResponse;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class ItemMapperTest {

    @Mock ItemPhotoMapper itemPhotoMapper;

    ItemMapper mapper;

    static final UUID ORG = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mapper = new ItemMapper(itemPhotoMapper);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Collection collection(String name) {
        UUID id = UUID.randomUUID();
        return Collection.builder()
                .id(id)
                .name(name)
                .type(CollectionType.ARTWORK)
                .organizationId(ORG)
                .rootCollectionId(id)
                .build();
    }

    private static Item item(String name, Collection collection) {
        return Item.builder()
                .id(UUID.randomUUID())
                .organizationId(ORG)
                .name(name)
                .collection(collection)
                .customValues(new HashMap<>())
                .build();
    }

    private static ItemPhoto photo(Item item) {
        return ItemPhoto.builder()
                .id(UUID.randomUUID())
                .item(item)
                .organizationId(ORG)
                .storageKey("photos/" + item.getId() + "/photo")
                .originalName("photo.jpg")
                .contentType("image/jpeg")
                .sizeBytes(1024L)
                .position(0)
                .build();
    }

    private static Creator creator(String displayName, CreatorType type) {
        return Creator.builder()
                .id(UUID.randomUUID())
                .organizationId(ORG)
                .name(displayName)
                .type(type)
                .build();
    }

    private static ItemCreator itemCreator(Item item, Creator creator, String role) {
        return ItemCreator.builder()
                .id(new ItemCreatorId(item.getId(), creator.getId()))
                .item(item)
                .creator(creator)
                .role(role)
                .build();
    }

    // ── toResponse ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("toResponse")
    class ToResponse {

        @Test
        void mapsAllFields_andPassesCreatorsThrough() {
            Collection col = collection("Sbírka");
            Item item = item("Krajina", col);
            item.setInventoryNumber("2026-001");
            item.getCustomValues().put("width_mm", 500);
            ItemCreatorResponse cr = new ItemCreatorResponse(UUID.randomUUID(), "Picasso", CreatorType.INDIVIDUAL, "painter");

            ItemResponse response = mapper.toResponse(item, List.of(cr));

            assertThat(response.id()).isEqualTo(item.getId());
            assertThat(response.name()).isEqualTo("Krajina");
            assertThat(response.inventoryNumber()).isEqualTo("2026-001");
            assertThat(response.collectionId()).isEqualTo(col.getId());
            assertThat(response.customValues()).containsEntry("width_mm", 500);
            assertThat(response.creators()).containsExactly(cr);
        }

        @Test
        void acceptsEmptyCreatorsList() {
            Item item = item("Krajina", collection("Sbírka"));

            ItemResponse response = mapper.toResponse(item, List.of());

            assertThat(response.creators()).isEmpty();
        }
    }

    // ── toListResponse ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("toListResponse")
    class ToListResponse {

        @Test
        void looksUpPhotoAndCreators_byItemId() {
            Item item = item("Krajina", collection("Galerie"));
            ItemListItemResponse.MainPhotoSummary photo =
                    new ItemListItemResponse.MainPhotoSummary(UUID.randomUUID(), Map.of("thumb", "url"));
            CreatorSummary cs = new CreatorSummary(UUID.randomUUID(), "Author", CreatorType.INDIVIDUAL);
            Map<UUID, ItemListItemResponse.MainPhotoSummary> photos = Map.of(item.getId(), photo);
            Map<UUID, List<CreatorSummary>> creators = Map.of(item.getId(), List.of(cs));

            ItemListItemResponse response = mapper.toListResponse(item, photos, creators);

            assertThat(response.id()).isEqualTo(item.getId());
            assertThat(response.collectionName()).isEqualTo("Galerie");
            assertThat(response.mainPhoto()).isEqualTo(photo);
            assertThat(response.creators()).containsExactly(cs);
        }

        @Test
        void returnsEmptyCreators_whenItemHasNoEntry() {
            // Items not present in creator map default to an empty list (avoid NPE)
            Item item = item("Item", collection("Sbírka"));

            ItemListItemResponse response = mapper.toListResponse(item, Map.of(), Map.of());

            assertThat(response.creators()).isEmpty();
            assertThat(response.mainPhoto()).isNull();
        }
    }

    // ── toSuggestResponse ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("toSuggestResponse")
    class ToSuggestResponse {

        @Test
        void extractsThumbnailUrl_fromVariantsMap() {
            Item item = item("Krajina", collection("Galerie"));
            ItemListItemResponse.MainPhotoSummary photo =
                    new ItemListItemResponse.MainPhotoSummary(UUID.randomUUID(),
                            Map.of("thumb", "https://cdn/thumb.jpg", "md", "https://cdn/md.jpg"));

            ItemSuggestResponse response = mapper.toSuggestResponse(item, Map.of(item.getId(), photo));

            assertThat(response.thumbnailUrl()).isEqualTo("https://cdn/thumb.jpg");
            assertThat(response.collectionName()).isEqualTo("Galerie");
        }

        @Test
        void thumbnailUrlIsNull_whenItemHasNoPhoto() {
            Item item = item("Item", collection("Sbírka"));

            ItemSuggestResponse response = mapper.toSuggestResponse(item, Map.of());

            assertThat(response.thumbnailUrl()).isNull();
        }
    }

    // ── buildPhotoMap ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("buildPhotoMap")
    class BuildPhotoMap {

        @Test
        void returnsEmptyMap_forEmptyList() {
            assertThat(mapper.buildPhotoMap(List.of())).isEmpty();
        }

        @Test
        void buildsMapKeyedByItemId() {
            Item itemA = item("A", collection("X"));
            Item itemB = item("B", collection("Y"));
            ItemPhoto photoA = photo(itemA);
            ItemPhoto photoB = photo(itemB);
            // ItemPhotoMapper.toResponse is mocked — return a stub response carrying any variants map
            lenient().when(itemPhotoMapper.toResponse(any())).thenAnswer(inv -> {
                ItemPhoto p = inv.getArgument(0);
                return new ItemPhotoResponse(p.getId(), p.getOriginalName(), p.getContentType(),
                        p.getSizeBytes(), p.getPosition(), Map.of("thumb", "url-" + p.getId()));
            });

            Map<UUID, ItemListItemResponse.MainPhotoSummary> result =
                    mapper.buildPhotoMap(List.of(photoA, photoB));

            assertThat(result).hasSize(2);
            assertThat(result.get(itemA.getId()).id()).isEqualTo(photoA.getId());
            assertThat(result.get(itemB.getId()).id()).isEqualTo(photoB.getId());
        }
    }

    // ── buildCreatorMap ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("buildCreatorMap")
    class BuildCreatorMap {

        @Test
        void returnsEmptyMap_forEmptyList() {
            assertThat(mapper.buildCreatorMap(List.of())).isEmpty();
        }

        @Test
        void groupsCreators_byItemId() {
            Item item = item("Item", collection("Sbírka"));
            Creator c1 = creator("Author 1", CreatorType.INDIVIDUAL);
            Creator c2 = creator("Org Name", CreatorType.ORGANIZATION);

            Map<UUID, List<CreatorSummary>> result =
                    mapper.buildCreatorMap(List.of(itemCreator(item, c1, null), itemCreator(item, c2, "donor")));

            assertThat(result).containsOnlyKeys(item.getId());
            assertThat(result.get(item.getId())).hasSize(2);
            assertThat(result.get(item.getId()).get(0).name()).isEqualTo("Author 1");
            assertThat(result.get(item.getId()).get(0).type()).isEqualTo(CreatorType.INDIVIDUAL);
            assertThat(result.get(item.getId()).get(1).name()).isEqualTo("Org Name");
        }

        @Test
        void groupsCreators_acrossMultipleItems() {
            Item itemA = item("A", collection("Sbírka"));
            Item itemB = item("B", collection("Sbírka"));
            Creator c = creator("Shared Author", CreatorType.INDIVIDUAL);

            Map<UUID, List<CreatorSummary>> result =
                    mapper.buildCreatorMap(List.of(itemCreator(itemA, c, null), itemCreator(itemB, c, null)));

            assertThat(result).containsOnlyKeys(itemA.getId(), itemB.getId());
            assertThat(result.get(itemA.getId())).hasSize(1);
            assertThat(result.get(itemB.getId())).hasSize(1);
        }
    }

    // ── toItemCreatorResponses ────────────────────────────────────────────────

    @Nested
    @DisplayName("toItemCreatorResponses")
    class ToItemCreatorResponses {

        @Test
        void returnsEmptyList_forEmptyInput() {
            assertThat(mapper.toItemCreatorResponses(List.of())).isEmpty();
        }

        @Test
        void mapsAllFields_includingRole() {
            Item item = item("Item", collection("Sbírka"));
            Creator c = creator("Picasso", CreatorType.INDIVIDUAL);
            ItemCreator ic = itemCreator(item, c, "painter");

            List<ItemCreatorResponse> result = mapper.toItemCreatorResponses(List.of(ic));

            assertThat(result).hasSize(1);
            assertThat(result.getFirst().creatorId()).isEqualTo(c.getId());
            assertThat(result.getFirst().name()).isEqualTo("Picasso");
            assertThat(result.getFirst().type()).isEqualTo(CreatorType.INDIVIDUAL);
            assertThat(result.getFirst().role()).isEqualTo("painter");
        }

        @Test
        void preservesNullRole() {
            Item item = item("Item", collection("Sbírka"));
            Creator c = creator("Name", CreatorType.ORGANIZATION);

            List<ItemCreatorResponse> result = mapper.toItemCreatorResponses(
                    List.of(itemCreator(item, c, null)));

            assertThat(result.getFirst().role()).isNull();
        }
    }
}
