package cz.artcollectionmanager.feature.collection.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.collection.dto.*;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.collection.exception.DuplicateAttributeKeyException;
import cz.artcollectionmanager.feature.collection.model.*;
import cz.artcollectionmanager.feature.collection.mapper.CollectionMapper;
import cz.artcollectionmanager.feature.collection.repository.*;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CollectionServiceTest {

    @Mock CollectionRepository collectionRepository;
    @Mock CollectionAttributeRepository attributeRepository;
    @Mock CollectionAttributeOptionRepository optionRepository;
    @Spy  CollectionMapper collectionMapper;
    @Mock ItemRepository itemRepository;
    @InjectMocks CollectionService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID COL_ID = UUID.randomUUID();
    static final UUID ROOT_ID = UUID.randomUUID();

    @BeforeEach
    void setTenant() {
        TenantContext.set(TENANT);
    }

    @AfterEach
    void clearTenant() { TenantContext.clear(); }

    private Collection col(UUID id) {
        return Collection.builder()
                .id(id)
                .name("Test")
                .type(CollectionType.ARTWORK)
                .organizationId(TENANT)
                .rootCollectionId(id)
                .build();
    }

    private Collection subCol(UUID id, Collection root) {
        return Collection.builder()
                .id(id)
                .name("Sub")
                .type(root.getType())
                .organizationId(TENANT)
                .parent(root)
                .rootCollectionId(root.getId())
                .build();
    }

    // ── getById ──────────────────────────────────────────────────────────────

    @Test
    void getById_returnsResponse_whenFound() {
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
        when(collectionRepository.countByParentId(COL_ID)).thenReturn(0L);

        CollectionResponse response = service.getById(COL_ID);

        assertThat(response.id()).isEqualTo(COL_ID);
        assertThat(response.name()).isEqualTo("Test");
    }

    @Test
    void getById_throwsNotFound_whenCollectionBelongsToDifferentTenant() {
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(COL_ID))
                .isInstanceOf(CollectionNotFoundException.class);
    }

    // ── create ───────────────────────────────────────────────────────────────

    @Test
    void create_createsRootCollection_whenNoParentId() {
        when(collectionRepository.save(any())).thenReturn(col(COL_ID));

        service.create(new CreateCollectionRequest("Obrazy", null, CollectionType.ARTWORK, null));

        // Parent lookup must not happen when parentId is null.
        verify(collectionRepository, never()).findByIdAndOrganizationId(any(), any());
        // Two saves for root: initial + set rootCollectionId.
        verify(collectionRepository, atLeastOnce()).save(argThat(c -> c.getParent() == null));
    }

    @Test
    void create_linksParent_whenParentIdProvided() {
        UUID parentId = UUID.randomUUID();
        Collection parent = col(parentId);
        when(collectionRepository.findByIdAndOrganizationId(parentId, TENANT)).thenReturn(Optional.of(parent));
        Collection saved = col(COL_ID);
        saved.setParent(parent);
        when(collectionRepository.save(any())).thenReturn(saved);

        CollectionResponse response = service.create(new CreateCollectionRequest("Sub", null, CollectionType.ARTWORK, parentId));

        assertThat(response.parentId()).isEqualTo(parentId);
    }

    @Test
    void create_throwsNotFound_whenParentIdNotInTenant() {
        UUID parentId = UUID.randomUUID();
        when(collectionRepository.findByIdAndOrganizationId(parentId, TENANT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new CreateCollectionRequest("Sub", null, CollectionType.ARTWORK, parentId)))
                .isInstanceOf(CollectionNotFoundException.class);
    }

    // ── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_deletesCollectionAndAttributes() {
        Collection c = col(COL_ID);
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
        when(collectionRepository.findByParentId(COL_ID)).thenReturn(List.of());
        when(attributeRepository.findByCollectionIdOrderByPosition(COL_ID)).thenReturn(List.of());
        when(itemRepository.existsByCollectionIdIn(any())).thenReturn(false);

        service.delete(COL_ID);

        verify(attributeRepository).deleteByCollectionId(COL_ID);
        verify(collectionRepository).delete(c);
    }

    @Test
    void delete_deletesChildrenBeforeParent() {
        UUID childId = UUID.randomUUID();
        Collection parent = col(COL_ID);
        Collection child = col(childId);
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(parent));
        when(collectionRepository.findByParentId(COL_ID)).thenReturn(List.of(child));
        when(collectionRepository.findByParentId(childId)).thenReturn(List.of());
        when(attributeRepository.findByCollectionIdOrderByPosition(any())).thenReturn(List.of());
        when(itemRepository.existsByCollectionIdIn(any())).thenReturn(false);

        service.delete(COL_ID);

        InOrder order = inOrder(collectionRepository);
        order.verify(collectionRepository).delete(child);
        order.verify(collectionRepository).delete(parent);
    }

    @Test
    void delete_throwsNotFound_whenCollectionNotInTenant() {
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(COL_ID))
                .isInstanceOf(CollectionNotFoundException.class);
    }

    // ── createAttribute ──────────────────────────────────────────────────────

    @Test
    void createAttribute_generatesKeyFromCzechName() {
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
        when(attributeRepository.existsByCollectionIdAndKey(COL_ID, "pojistna_hodnota")).thenReturn(false);
        when(attributeRepository.countByCollectionId(COL_ID)).thenReturn(0);
        when(attributeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CollectionAttributeResponse response = service.createAttribute(COL_ID,
                new CreateAttributeRequest("Pojistná hodnota", AttributeDataType.NUMBER, false, null, null));

        assertThat(response.key()).isEqualTo("pojistna_hodnota");
    }

    @Test
    void createAttribute_throwsDuplicateKey_whenKeyAlreadyExists() {
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
        when(attributeRepository.existsByCollectionIdAndKey(COL_ID, "nazev")).thenReturn(true);

        assertThatThrownBy(() -> service.createAttribute(COL_ID,
                new CreateAttributeRequest("Název", AttributeDataType.TEXT, false, null, null)))
                .isInstanceOf(DuplicateAttributeKeyException.class);
        verify(attributeRepository, never()).save(any());
    }

    @Test
    void createAttribute_appendsToEnd() {
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
        when(attributeRepository.existsByCollectionIdAndKey(any(), any())).thenReturn(false);
        when(attributeRepository.countByCollectionId(COL_ID)).thenReturn(3);
        ArgumentCaptor<CollectionAttribute> captor = ArgumentCaptor.forClass(CollectionAttribute.class);
        when(attributeRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.createAttribute(COL_ID, new CreateAttributeRequest("Rok vzniku", AttributeDataType.NUMBER, false, null, null));

        assertThat(captor.getValue().getPosition()).isEqualTo(3);
    }

    @Test
    void createAttribute_ignoresOptions_forNonSelectType() {
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
        when(attributeRepository.existsByCollectionIdAndKey(any(), any())).thenReturn(false);
        when(attributeRepository.countByCollectionId(any())).thenReturn(0);
        when(attributeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.createAttribute(COL_ID, new CreateAttributeRequest("Technika", AttributeDataType.TEXT, false,
                List.of(new AttributeOptionDto("Olej", "oil")), null));

        verify(optionRepository, never()).save(any());
    }

    @Test
    void createAttribute_savesOptions_forSelectType() {
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
        when(attributeRepository.existsByCollectionIdAndKey(any(), any())).thenReturn(false);
        when(attributeRepository.countByCollectionId(any())).thenReturn(0);
        when(attributeRepository.save(any(CollectionAttribute.class))).thenAnswer(inv -> inv.getArgument(0));
        when(optionRepository.findByAttributeIdOrderByPosition(any())).thenReturn(List.of());

        service.createAttribute(COL_ID, new CreateAttributeRequest("Technika", AttributeDataType.SELECT, false,
                List.of(new AttributeOptionDto("Olej", "oil"), new AttributeOptionDto("Akvarel", "watercolor")), null));

        verify(optionRepository, times(2)).save(any());
    }

    @Test
    void createAttribute_onSubcollection_savesAttributeOnRootCollection() {
        Collection root = col(ROOT_ID);
        Collection child = subCol(COL_ID, root);
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(child));
        when(collectionRepository.findByIdAndOrganizationId(ROOT_ID, TENANT)).thenReturn(Optional.of(root));
        when(attributeRepository.existsByCollectionIdAndKey(ROOT_ID, "technika")).thenReturn(false);
        when(attributeRepository.countByCollectionId(ROOT_ID)).thenReturn(2);
        ArgumentCaptor<CollectionAttribute> captor = ArgumentCaptor.forClass(CollectionAttribute.class);
        when(attributeRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.createAttribute(COL_ID,
                new CreateAttributeRequest("Technika", AttributeDataType.TEXT, false, null, null));

        assertThat(captor.getValue().getCollection().getId()).isEqualTo(ROOT_ID);
        assertThat(captor.getValue().getPosition()).isEqualTo(2);
    }

    // ── updateAttribute ──────────────────────────────────────────────────────

    @Test
    void updateAttribute_replacesOptions_forSelectType() {
        UUID attrId = UUID.randomUUID();
        Collection c = col(COL_ID);
        CollectionAttribute attr = CollectionAttribute.builder()
                .id(attrId).collection(c).name("Technika").key("technika").dataType(AttributeDataType.SELECT).build();
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
        when(attributeRepository.findByIdAndCollectionId(attrId, COL_ID)).thenReturn(Optional.of(attr));
        when(optionRepository.findByAttributeIdOrderByPosition(attrId)).thenReturn(List.of());

        service.updateAttribute(COL_ID, attrId, new UpdateAttributeRequest("Technika", false,
                List.of(new AttributeOptionDto("Olej", "oil")), null));

        verify(optionRepository).deleteByAttributeId(attrId);
        verify(optionRepository).save(any());
    }

    @Test
    void updateAttribute_doesNotTouchOptions_forNonSelectType() {
        UUID attrId = UUID.randomUUID();
        Collection c = col(COL_ID);
        CollectionAttribute attr = CollectionAttribute.builder()
                .id(attrId).collection(c).name("Rok").key("rok").dataType(AttributeDataType.NUMBER).build();
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
        when(attributeRepository.findByIdAndCollectionId(attrId, COL_ID)).thenReturn(Optional.of(attr));

        service.updateAttribute(COL_ID, attrId, new UpdateAttributeRequest("Rok vzniku", true, null, null));

        verify(optionRepository, never()).deleteByAttributeId(any());
        verify(optionRepository, never()).save(any());
    }

    @Test
    void updateAttribute_onSubcollection_findsAttributeOnRootCollection() {
        UUID attrId = UUID.randomUUID();
        Collection root = col(ROOT_ID);
        Collection child = subCol(COL_ID, root);
        CollectionAttribute attr = CollectionAttribute.builder()
                .id(attrId).collection(root).name("Rok").key("rok").dataType(AttributeDataType.NUMBER).build();
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(child));
        when(collectionRepository.findByIdAndOrganizationId(ROOT_ID, TENANT)).thenReturn(Optional.of(root));
        when(attributeRepository.findByIdAndCollectionId(attrId, ROOT_ID)).thenReturn(Optional.of(attr));

        service.updateAttribute(COL_ID, attrId, new UpdateAttributeRequest("Rok vzniku", true, null, null));

        assertThat(attr.getName()).isEqualTo("Rok vzniku");
        assertThat(attr.isRequired()).isTrue();
    }

    // ── reorderAttributes ────────────────────────────────────────────────────

    @Test
    void reorderAttributes_silentlyIgnoresUnknownIds() {
        UUID unknownId = UUID.randomUUID();
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
        when(attributeRepository.findByIdAndCollectionId(unknownId, COL_ID)).thenReturn(Optional.empty());

        assertThatNoException().isThrownBy(() -> service.reorderAttributes(COL_ID,
                new ReorderAttributesRequest(List.of(new ReorderAttributesRequest.Item(unknownId, 0)))));
        verify(attributeRepository, never()).save(any());
    }

    @Test
    void reorderAttributes_onSubcollection_reordersRootAttributes() {
        UUID attrId = UUID.randomUUID();
        Collection root = col(ROOT_ID);
        Collection child = subCol(COL_ID, root);
        CollectionAttribute attr = CollectionAttribute.builder()
                .id(attrId).collection(root).name("Rok").key("rok").dataType(AttributeDataType.NUMBER).build();
        when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(child));
        when(collectionRepository.findByIdAndOrganizationId(ROOT_ID, TENANT)).thenReturn(Optional.of(root));
        when(attributeRepository.findByIdAndCollectionId(attrId, ROOT_ID)).thenReturn(Optional.of(attr));

        service.reorderAttributes(COL_ID,
                new ReorderAttributesRequest(List.of(new ReorderAttributesRequest.Item(attrId, 5))));

        assertThat(attr.getPosition()).isEqualTo(5);
        verify(attributeRepository).save(attr);
    }
}
