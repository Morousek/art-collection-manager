package cz.artcollectionmanager.feature.item.service;

import cz.artcollectionmanager.common.storage.StorageService;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.collection.model.AttributeDataType;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionAttribute;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.collection.repository.CollectionAttributeRepository;
import cz.artcollectionmanager.feature.collection.repository.CollectionRepository;
import cz.artcollectionmanager.feature.creator.repository.ItemCreatorRepository;
import cz.artcollectionmanager.feature.document.model.ItemDocument;
import cz.artcollectionmanager.feature.document.repository.ItemDocumentRepository;
import cz.artcollectionmanager.feature.item.dto.UpdateItemRequest;
import cz.artcollectionmanager.feature.item.exception.InvalidItemCustomValuesException;
import cz.artcollectionmanager.feature.item.mapper.ItemMapper;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import cz.artcollectionmanager.feature.item.repository.ItemPhotoRepository;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock ItemRepository itemRepository;
    @Mock CollectionRepository collectionRepository;
    @Mock CollectionAttributeRepository attributeRepository;
    @Mock ItemPhotoRepository photoRepository;
    @Mock ItemDocumentRepository documentRepository;
    @Mock ItemCreatorRepository itemCreatorRepository;
    @Mock ItemMapper itemMapper;
    @Mock StorageService storageService;
    @InjectMocks ItemService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID ITEM_ID = UUID.randomUUID();

    @BeforeEach
    void setTenant() {
        TenantContext.set(TENANT);
    }

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void delete_removesStorageObjectsBeforeDeletingItem() {
        Item item = Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").build();
        ItemPhoto photo = ItemPhoto.builder().storageKey("photos/item/photo").build();
        ItemDocument document = ItemDocument.builder().storageKey("documents/item/document").build();

        when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
        when(photoRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(photo));
        when(documentRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(document));

        service.delete(ITEM_ID);

        verify(storageService).deleteWithVariants(eq("photos/item/photo"), any());
        verify(storageService).deleteFile("documents/item/document");
        verify(itemRepository).delete(item);
    }

    @Test
    void delete_ignoresAttachmentsWithoutStorageKey() {
        Item item = Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").build();
        ItemPhoto photo = ItemPhoto.builder().storageKey(null).build();
        ItemDocument document = ItemDocument.builder().storageKey(null).build();

        when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
        when(photoRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(photo));
        when(documentRepository.findByItemIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(List.of(document));

        service.delete(ITEM_ID);

        verify(storageService, never()).deleteWithVariants(any(), any());
        verify(storageService, never()).deleteFile(any());
        verify(itemRepository).delete(item);
    }

    @Test
    void update_rejectsUnknownCustomValueKey() {
        Collection collection = collection();
        Item item = Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").collection(collection).build();
        when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
        when(attributeRepository.findByCollectionIdOrderByPosition(collection.getRootCollectionId()))
                .thenReturn(List.of(attribute("width_mm", AttributeDataType.NUMBER, false)));

        assertThatThrownBy(() -> service.update(ITEM_ID,
                new UpdateItemRequest("Item", null, Map.of("unknown", "value"))))
                .isInstanceOf(InvalidItemCustomValuesException.class);
    }

    @Test
    void update_rejectsInvalidCustomValueType() {
        Collection collection = collection();
        Item item = Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").collection(collection).build();
        when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
        when(attributeRepository.findByCollectionIdOrderByPosition(collection.getRootCollectionId()))
                .thenReturn(List.of(attribute("width_mm", AttributeDataType.NUMBER, false)));

        assertThatThrownBy(() -> service.update(ITEM_ID,
                new UpdateItemRequest("Item", null, Map.of("width_mm", "not-a-number"))))
                .isInstanceOf(InvalidItemCustomValuesException.class);
    }

    @Test
    void update_requiresRequiredCustomValue() {
        Collection collection = collection();
        Item item = Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").collection(collection).build();
        when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
        when(attributeRepository.findByCollectionIdOrderByPosition(collection.getRootCollectionId()))
                .thenReturn(List.of(attribute("width_mm", AttributeDataType.NUMBER, true)));

        assertThatThrownBy(() -> service.update(ITEM_ID,
                new UpdateItemRequest("Item", null, Map.of())))
                .isInstanceOf(InvalidItemCustomValuesException.class);
    }

    private Collection collection() {
        UUID collectionId = UUID.randomUUID();
        return Collection.builder()
                .id(collectionId)
                .name("Collection")
                .type(CollectionType.ARTWORK)
                .organizationId(TENANT)
                .rootCollectionId(collectionId)
                .build();
    }

    private CollectionAttribute attribute(String key, AttributeDataType type, boolean required) {
        return CollectionAttribute.builder()
                .key(key)
                .name(key)
                .dataType(type)
                .required(required)
                .build();
    }
}
