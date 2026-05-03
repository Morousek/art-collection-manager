package cz.artcollectionmanager.feature.collection.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.collection.dto.AttributeOptionDto;
import cz.artcollectionmanager.feature.collection.dto.CollectionAttributeResponse;
import cz.artcollectionmanager.feature.collection.dto.CollectionResponse;
import cz.artcollectionmanager.feature.collection.dto.CreateAttributeRequest;
import cz.artcollectionmanager.feature.collection.dto.CreateCollectionRequest;
import cz.artcollectionmanager.feature.collection.dto.ReorderAttributesRequest;
import cz.artcollectionmanager.feature.collection.dto.UpdateAttributeRequest;
import cz.artcollectionmanager.feature.collection.dto.UpdateCollectionRequest;
import cz.artcollectionmanager.feature.collection.exception.CollectionDepthExceededException;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotEmptyException;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.collection.exception.CollectionTypeMismatchException;
import cz.artcollectionmanager.feature.collection.exception.DuplicateAttributeKeyException;
import cz.artcollectionmanager.feature.collection.exception.SystemAttributeCannotBeDeletedException;
import cz.artcollectionmanager.feature.collection.exception.SystemAttributeCannotBeUpdatedException;
import cz.artcollectionmanager.feature.collection.mapper.CollectionMapper;
import cz.artcollectionmanager.feature.collection.model.AttributeDataType;
import cz.artcollectionmanager.feature.collection.model.AttributeSection;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionAttribute;
import cz.artcollectionmanager.feature.collection.model.CollectionAttributeOption;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.collection.repository.CollectionAttributeOptionRepository;
import cz.artcollectionmanager.feature.collection.repository.CollectionAttributeRepository;
import cz.artcollectionmanager.feature.collection.repository.CollectionRepository;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CollectionServiceTest {

    @Mock CollectionRepository collectionRepository;
    @Mock CollectionAttributeRepository attributeRepository;
    @Mock CollectionAttributeOptionRepository optionRepository;
    @Spy CollectionMapper collectionMapper;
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
    void clearTenant() {
        TenantContext.clear();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static Collection col(UUID id) {
        return Collection.builder()
                .id(id)
                .name("Test")
                .type(CollectionType.ARTWORK)
                .organizationId(TENANT)
                .rootCollectionId(id)
                .build();
    }

    private static Collection subCol(UUID id, Collection root) {
        return Collection.builder()
                .id(id)
                .name("Sub")
                .type(root.getType())
                .organizationId(TENANT)
                .parent(root)
                .rootCollectionId(root.getId())
                .build();
    }

    // ── GetAll ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAll")
    class GetAll {

        @Test
        void returnsEmptyList_whenNoCollections() {
            when(collectionRepository.findByOrganizationId(TENANT)).thenReturn(List.of());
            when(itemRepository.countItemsRecursiveByOrganizationId(TENANT)).thenReturn(List.of());
            when(collectionRepository.countChildrenByOrganizationId(TENANT)).thenReturn(List.of());

            assertThat(service.getAll()).isEmpty();
        }

        @Test
        void returnsCollections_withItemAndChildCounts() {
            UUID c1Id = UUID.randomUUID();
            UUID c2Id = UUID.randomUUID();
            when(collectionRepository.findByOrganizationId(TENANT)).thenReturn(List.of(col(c1Id), col(c2Id)));
            when(itemRepository.countItemsRecursiveByOrganizationId(TENANT))
                    .thenReturn(List.<Object[]>of(new Object[]{c1Id, 5L}));
            when(collectionRepository.countChildrenByOrganizationId(TENANT))
                    .thenReturn(List.<Object[]>of(new Object[]{c1Id, 2L}));

            List<CollectionResponse> result = service.getAll();

            assertThat(result).hasSize(2);
            assertThat(result.get(0).itemCount()).isEqualTo(5L);
            assertThat(result.get(0).childCount()).isEqualTo(2L);
            // Collection without explicit count entries gets 0
            assertThat(result.get(1).itemCount()).isZero();
            assertThat(result.get(1).childCount()).isZero();
        }
    }

    // ── GetById ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returnsResponse_whenFound() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(itemRepository.countByCollectionIdRecursive(COL_ID, TENANT)).thenReturn(0L);
            when(collectionRepository.countByParentId(COL_ID)).thenReturn(0L);

            CollectionResponse response = service.getById(COL_ID);

            assertThat(response.id()).isEqualTo(COL_ID);
            assertThat(response.name()).isEqualTo("Test");
        }

        @Test
        void includesRecursiveItemCount_andDirectChildCount() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(itemRepository.countByCollectionIdRecursive(COL_ID, TENANT)).thenReturn(42L);
            when(collectionRepository.countByParentId(COL_ID)).thenReturn(3L);

            CollectionResponse response = service.getById(COL_ID);

            assertThat(response.itemCount()).isEqualTo(42L);
            assertThat(response.childCount()).isEqualTo(3L);
        }

        @Test
        void throwsNotFound_whenCollectionBelongsToDifferentTenant() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(COL_ID))
                    .isInstanceOf(CollectionNotFoundException.class);
        }
    }

    // ── Create ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void createsRootCollection_whenNoParentId() {
            when(collectionRepository.save(any())).thenReturn(col(COL_ID));

            service.create(new CreateCollectionRequest("Obrazy", null, CollectionType.ARTWORK, null));

            verify(collectionRepository, never()).findByIdAndOrganizationId(any(), any());
            verify(collectionRepository, atLeastOnce()).save(argThat(c -> c.getParent() == null));
        }

        @Test
        void setsRootCollectionId_toSelfId_forRoot() {
            // Root collection gets its own ID as rootCollectionId after second save
            when(collectionRepository.save(any())).thenAnswer(inv -> {
                Collection c = inv.getArgument(0);
                if (c.getId() == null) c.setId(COL_ID);
                return c;
            });

            service.create(new CreateCollectionRequest("Obrazy", null, CollectionType.ARTWORK, null));

            verify(collectionRepository, atLeastOnce()).save(argThat(c ->
                    c.getId() != null && c.getId().equals(c.getRootCollectionId())));
        }

        @Test
        void createsSystemAttributes_forCollectionType() {
            when(collectionRepository.save(any())).thenAnswer(inv -> {
                Collection c = inv.getArgument(0);
                if (c.getId() == null) c.setId(COL_ID);
                return c;
            });

            service.create(new CreateCollectionRequest("Obrazy", null, CollectionType.ARTWORK, null));

            // ARTWORK has 7 system attributes per memory; verify saveAll called with non-empty list
            ArgumentCaptor<List<CollectionAttribute>> captor =
                    ArgumentCaptor.forClass(List.class);
            verify(attributeRepository).saveAll(captor.capture());
            assertThat(captor.getValue()).isNotEmpty();
            assertThat(captor.getValue()).allMatch(CollectionAttribute::isSystem);
        }

        @Test
        void linksParent_whenParentIdProvided() {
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
        void doesNotCreateSystemAttributes_forSubcollection() {
            UUID parentId = UUID.randomUUID();
            Collection parent = col(parentId);
            when(collectionRepository.findByIdAndOrganizationId(parentId, TENANT)).thenReturn(Optional.of(parent));
            when(collectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.create(new CreateCollectionRequest("Sub", null, CollectionType.ARTWORK, parentId));

            verify(attributeRepository, never()).saveAll(any());
        }

        @Test
        void copiesRootCollectionId_fromParent_forSubcollection() {
            UUID parentId = UUID.randomUUID();
            Collection parent = col(parentId);  // root, rootCollectionId == parentId
            when(collectionRepository.findByIdAndOrganizationId(parentId, TENANT)).thenReturn(Optional.of(parent));
            when(collectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.create(new CreateCollectionRequest("Sub", null, CollectionType.ARTWORK, parentId));

            verify(collectionRepository).save(argThat(c -> parentId.equals(c.getRootCollectionId())));
        }

        @Test
        void throwsTypeMismatch_whenParentTypeDiffers() {
            UUID parentId = UUID.randomUUID();
            Collection parent = col(parentId);  // type = ARTWORK
            when(collectionRepository.findByIdAndOrganizationId(parentId, TENANT)).thenReturn(Optional.of(parent));

            assertThatThrownBy(() -> service.create(new CreateCollectionRequest(
                    "Sub", null, CollectionType.NUMISMATICS, parentId)))
                    .isInstanceOf(CollectionTypeMismatchException.class);
            verify(collectionRepository, never()).save(any());
        }

        @Test
        void throwsDepthExceeded_whenAddingChildToDepth4() {
            // Build chain of 4 ancestors: root -> c1 -> c2 -> c3 -> parent (depth 4)
            // Adding a child to parent would create depth 5 which exceeds MAX_NESTING_DEPTH
            UUID rootId = UUID.randomUUID();
            UUID c1Id = UUID.randomUUID();
            UUID c2Id = UUID.randomUUID();
            UUID c3Id = UUID.randomUUID();
            UUID parentId = UUID.randomUUID();
            Collection root = col(rootId);
            Collection c1 = subCol(c1Id, root);
            Collection c2 = subCol(c2Id, c1);
            Collection c3 = subCol(c3Id, c2);
            Collection parent = subCol(parentId, c3);
            when(collectionRepository.findByIdAndOrganizationId(parentId, TENANT)).thenReturn(Optional.of(parent));
            when(collectionRepository.findById(c3Id)).thenReturn(Optional.of(c3));
            when(collectionRepository.findById(c2Id)).thenReturn(Optional.of(c2));
            when(collectionRepository.findById(c1Id)).thenReturn(Optional.of(c1));
            when(collectionRepository.findById(rootId)).thenReturn(Optional.of(root));

            assertThatThrownBy(() -> service.create(new CreateCollectionRequest(
                    "Too deep", null, CollectionType.ARTWORK, parentId)))
                    .isInstanceOf(CollectionDepthExceededException.class);
            verify(collectionRepository, never()).save(any());
        }

        @Test
        void allowsCreatingChild_atDepth4() {
            // parent at depth 3 → child at depth 4 (still allowed, max depth 5 means max index 4)
            UUID rootId = UUID.randomUUID();
            UUID c1Id = UUID.randomUUID();
            UUID c2Id = UUID.randomUUID();
            UUID parentId = UUID.randomUUID();
            Collection root = col(rootId);
            Collection c1 = subCol(c1Id, root);
            Collection c2 = subCol(c2Id, c1);
            Collection parent = subCol(parentId, c2);
            when(collectionRepository.findByIdAndOrganizationId(parentId, TENANT)).thenReturn(Optional.of(parent));
            when(collectionRepository.findById(c2Id)).thenReturn(Optional.of(c2));
            when(collectionRepository.findById(c1Id)).thenReturn(Optional.of(c1));
            when(collectionRepository.findById(rootId)).thenReturn(Optional.of(root));
            when(collectionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            assertThatNoException().isThrownBy(() -> service.create(new CreateCollectionRequest(
                    "OK depth", null, CollectionType.ARTWORK, parentId)));
        }

        @Test
        void throwsNotFound_whenParentIdNotInTenant() {
            UUID parentId = UUID.randomUUID();
            when(collectionRepository.findByIdAndOrganizationId(parentId, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.create(new CreateCollectionRequest("Sub", null, CollectionType.ARTWORK, parentId)))
                    .isInstanceOf(CollectionNotFoundException.class);
        }
    }

    // ── Update ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        void updatesNameAndDescription() {
            Collection c = col(COL_ID);
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(collectionRepository.save(c)).thenReturn(c);

            service.update(COL_ID, new UpdateCollectionRequest("Nový název", "Nový popis"));

            assertThat(c.getName()).isEqualTo("Nový název");
            assertThat(c.getDescription()).isEqualTo("Nový popis");
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(COL_ID, new UpdateCollectionRequest("X", null)))
                    .isInstanceOf(CollectionNotFoundException.class);
        }

        @Test
        void doesNotChangeType_orParent() {
            Collection c = col(COL_ID);
            CollectionType originalType = c.getType();
            Collection originalParent = c.getParent();
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(collectionRepository.save(c)).thenReturn(c);

            service.update(COL_ID, new UpdateCollectionRequest("X", "Y"));

            assertThat(c.getType()).isEqualTo(originalType);
            assertThat(c.getParent()).isEqualTo(originalParent);
        }
    }

    // ── Delete ────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void deletesCollectionAndAttributes_whenEmpty() {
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
        void deletesChildrenBeforeParent() {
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
        void blocksDelete_ifAnyDescendantHasItems() {
            Collection c = col(COL_ID);
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(collectionRepository.findByParentId(COL_ID)).thenReturn(List.of());
            when(itemRepository.existsByCollectionIdIn(any())).thenReturn(true);

            assertThatThrownBy(() -> service.delete(COL_ID))
                    .isInstanceOf(CollectionNotEmptyException.class);
            verify(collectionRepository, never()).delete(any());
            verify(attributeRepository, never()).deleteByCollectionId(any());
        }

        @Test
        void deletesAttributeOptions_beforeAttributes() {
            // FK constraint requires options to be removed before their parent attribute
            Collection c = col(COL_ID);
            UUID attrId = UUID.randomUUID();
            CollectionAttribute attr = CollectionAttribute.builder()
                    .id(attrId).collection(c).name("Technika").key("technika").dataType(AttributeDataType.SELECT).build();
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(collectionRepository.findByParentId(COL_ID)).thenReturn(List.of());
            when(attributeRepository.findByCollectionIdOrderByPosition(COL_ID)).thenReturn(List.of(attr));
            when(itemRepository.existsByCollectionIdIn(any())).thenReturn(false);

            service.delete(COL_ID);

            InOrder order = inOrder(optionRepository, attributeRepository, collectionRepository);
            order.verify(optionRepository).deleteByAttributeId(attrId);
            order.verify(attributeRepository).deleteByCollectionId(COL_ID);
            order.verify(collectionRepository).delete(c);
        }

        @Test
        void throwsNotFound_whenCollectionNotInTenant() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(COL_ID))
                    .isInstanceOf(CollectionNotFoundException.class);
        }
    }

    // ── CreateAttribute ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("createAttribute")
    class CreateAttributeTest {

        @Test
        void generatesKeyFromCzechName() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(COL_ID, "pojistna_hodnota")).thenReturn(false);
            when(attributeRepository.countByCollectionId(COL_ID)).thenReturn(0);
            when(attributeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            CollectionAttributeResponse response = service.createAttribute(COL_ID,
                    new CreateAttributeRequest("Pojistná hodnota", AttributeDataType.NUMBER, false, null, null));

            assertThat(response.key()).isEqualTo("pojistna_hodnota");
        }

        @Test
        void generatesKey_replacingSpecialCharsWithUnderscores() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(eq(COL_ID), any())).thenReturn(false);
            when(attributeRepository.countByCollectionId(COL_ID)).thenReturn(0);
            when(attributeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            CollectionAttributeResponse response = service.createAttribute(COL_ID,
                    new CreateAttributeRequest("Width (mm) — primary!", AttributeDataType.NUMBER, false, null, null));

            assertThat(response.key()).isEqualTo("width_mm_primary");
        }

        @Test
        void stripsLeadingAndTrailingUnderscores_inKey() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(eq(COL_ID), any())).thenReturn(false);
            when(attributeRepository.countByCollectionId(COL_ID)).thenReturn(0);
            when(attributeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            CollectionAttributeResponse response = service.createAttribute(COL_ID,
                    new CreateAttributeRequest("--Název--", AttributeDataType.TEXT, false, null, null));

            assertThat(response.key()).isEqualTo("nazev");
        }

        @Test
        void throwsDuplicateKey_whenKeyAlreadyExists() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(COL_ID, "nazev")).thenReturn(true);

            assertThatThrownBy(() -> service.createAttribute(COL_ID,
                    new CreateAttributeRequest("Název", AttributeDataType.TEXT, false, null, null)))
                    .isInstanceOf(DuplicateAttributeKeyException.class);
            verify(attributeRepository, never()).save(any());
        }

        @Test
        void appendsToEnd_byPosition() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(any(), any())).thenReturn(false);
            when(attributeRepository.countByCollectionId(COL_ID)).thenReturn(3);
            ArgumentCaptor<CollectionAttribute> captor = ArgumentCaptor.forClass(CollectionAttribute.class);
            when(attributeRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.createAttribute(COL_ID, new CreateAttributeRequest("Rok vzniku", AttributeDataType.NUMBER, false, null, null));

            assertThat(captor.getValue().getPosition()).isEqualTo(3);
        }

        @Test
        void defaultsToOtherSection_whenNotProvided() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(any(), any())).thenReturn(false);
            when(attributeRepository.countByCollectionId(any())).thenReturn(0);
            ArgumentCaptor<CollectionAttribute> captor = ArgumentCaptor.forClass(CollectionAttribute.class);
            when(attributeRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.createAttribute(COL_ID,
                    new CreateAttributeRequest("Rok", AttributeDataType.NUMBER, false, null, null));

            assertThat(captor.getValue().getSection()).isEqualTo(AttributeSection.OTHER);
        }

        @Test
        void usesProvidedSection() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(any(), any())).thenReturn(false);
            when(attributeRepository.countByCollectionId(any())).thenReturn(0);
            ArgumentCaptor<CollectionAttribute> captor = ArgumentCaptor.forClass(CollectionAttribute.class);
            when(attributeRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.createAttribute(COL_ID,
                    new CreateAttributeRequest("Rok", AttributeDataType.NUMBER, false, null, AttributeSection.PARAMETERS));

            assertThat(captor.getValue().getSection()).isEqualTo(AttributeSection.PARAMETERS);
        }

        @Test
        void ignoresOptions_forNonSelectType() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(any(), any())).thenReturn(false);
            when(attributeRepository.countByCollectionId(any())).thenReturn(0);
            when(attributeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            service.createAttribute(COL_ID, new CreateAttributeRequest("Technika", AttributeDataType.TEXT, false,
                    List.of(new AttributeOptionDto("Olej", "oil")), null));

            verify(optionRepository, never()).save(any());
        }

        @Test
        void savesOptions_forSelectType() {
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
        void savesOptions_withCorrectPositions() {
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.existsByCollectionIdAndKey(any(), any())).thenReturn(false);
            when(attributeRepository.countByCollectionId(any())).thenReturn(0);
            when(attributeRepository.save(any(CollectionAttribute.class))).thenAnswer(inv -> inv.getArgument(0));
            when(optionRepository.findByAttributeIdOrderByPosition(any())).thenReturn(List.of());
            ArgumentCaptor<CollectionAttributeOption> captor = ArgumentCaptor.forClass(CollectionAttributeOption.class);
            when(optionRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.createAttribute(COL_ID, new CreateAttributeRequest("Technika", AttributeDataType.SELECT, false,
                    List.of(new AttributeOptionDto("A", "a"), new AttributeOptionDto("B", "b"), new AttributeOptionDto("C", "c")), null));

            List<CollectionAttributeOption> saved = captor.getAllValues();
            assertThat(saved).hasSize(3);
            assertThat(saved.get(0).getPosition()).isZero();
            assertThat(saved.get(1).getPosition()).isEqualTo(1);
            assertThat(saved.get(2).getPosition()).isEqualTo(2);
        }

        @Test
        void onSubcollection_savesAttributeOnRootCollection() {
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
    }

    // ── UpdateAttribute ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateAttribute")
    class UpdateAttributeTest {

        @Test
        void replacesOptions_forSelectType() {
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
        void doesNotTouchOptions_forNonSelectType() {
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
        void onSubcollection_findsAttributeOnRootCollection() {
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

        @Test
        void throwsSystemAttributeCannotBeUpdated_forSystemAttribute() {
            UUID attrId = UUID.randomUUID();
            Collection c = col(COL_ID);
            CollectionAttribute attr = CollectionAttribute.builder()
                    .id(attrId).collection(c).name("Description").key("description")
                    .dataType(AttributeDataType.TEXT).system(true).build();
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(attributeRepository.findByIdAndCollectionId(attrId, COL_ID)).thenReturn(Optional.of(attr));

            assertThatThrownBy(() -> service.updateAttribute(COL_ID, attrId,
                    new UpdateAttributeRequest("X", true, null, null)))
                    .isInstanceOf(SystemAttributeCannotBeUpdatedException.class);
            verify(attributeRepository, never()).save(any());
        }

        @Test
        void keepsKeyImmutable() {
            // Renaming attribute must NOT change its key (would corrupt JSONB values in items)
            UUID attrId = UUID.randomUUID();
            Collection c = col(COL_ID);
            CollectionAttribute attr = CollectionAttribute.builder()
                    .id(attrId).collection(c).name("Original").key("original_key")
                    .dataType(AttributeDataType.TEXT).build();
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(attributeRepository.findByIdAndCollectionId(attrId, COL_ID)).thenReturn(Optional.of(attr));

            service.updateAttribute(COL_ID, attrId, new UpdateAttributeRequest("Renamed", false, null, null));

            assertThat(attr.getKey()).isEqualTo("original_key");
        }
    }

    // ── DeleteAttribute ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteAttribute")
    class DeleteAttributeTest {

        @Test
        void deletesAttribute_andItsOptions() {
            UUID attrId = UUID.randomUUID();
            Collection c = col(COL_ID);
            CollectionAttribute attr = CollectionAttribute.builder()
                    .id(attrId).collection(c).name("Technika").key("technika")
                    .dataType(AttributeDataType.SELECT).build();
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(attributeRepository.findByIdAndCollectionId(attrId, COL_ID)).thenReturn(Optional.of(attr));

            service.deleteAttribute(COL_ID, attrId);

            InOrder order = inOrder(optionRepository, attributeRepository);
            order.verify(optionRepository).deleteByAttributeId(attrId);
            order.verify(attributeRepository).delete(attr);
        }

        @Test
        void throwsSystemAttributeCannotBeDeleted_forSystemAttribute() {
            UUID attrId = UUID.randomUUID();
            Collection c = col(COL_ID);
            CollectionAttribute attr = CollectionAttribute.builder()
                    .id(attrId).collection(c).name("Description").key("description")
                    .dataType(AttributeDataType.TEXT).system(true).build();
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(attributeRepository.findByIdAndCollectionId(attrId, COL_ID)).thenReturn(Optional.of(attr));

            assertThatThrownBy(() -> service.deleteAttribute(COL_ID, attrId))
                    .isInstanceOf(SystemAttributeCannotBeDeletedException.class);
            verify(attributeRepository, never()).delete(any());
            verify(optionRepository, never()).deleteByAttributeId(any());
        }
    }

    // ── ReorderAttributes ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("reorderAttributes")
    class ReorderAttributesTest {

        @Test
        void silentlyIgnoresUnknownIds() {
            UUID unknownId = UUID.randomUUID();
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(col(COL_ID)));
            when(attributeRepository.findByIdAndCollectionId(unknownId, COL_ID)).thenReturn(Optional.empty());

            assertThatNoException().isThrownBy(() -> service.reorderAttributes(COL_ID,
                    new ReorderAttributesRequest(List.of(new ReorderAttributesRequest.Item(unknownId, 0)))));
            verify(attributeRepository, never()).save(any());
        }

        @Test
        void reordersMultipleAttributes_inOneCall() {
            UUID a1 = UUID.randomUUID();
            UUID a2 = UUID.randomUUID();
            UUID a3 = UUID.randomUUID();
            Collection c = col(COL_ID);
            CollectionAttribute attr1 = CollectionAttribute.builder().id(a1).collection(c).name("A1")
                    .key("a1").dataType(AttributeDataType.TEXT).build();
            CollectionAttribute attr2 = CollectionAttribute.builder().id(a2).collection(c).name("A2")
                    .key("a2").dataType(AttributeDataType.TEXT).build();
            CollectionAttribute attr3 = CollectionAttribute.builder().id(a3).collection(c).name("A3")
                    .key("a3").dataType(AttributeDataType.TEXT).build();
            when(collectionRepository.findByIdAndOrganizationId(COL_ID, TENANT)).thenReturn(Optional.of(c));
            when(attributeRepository.findByIdAndCollectionId(a1, COL_ID)).thenReturn(Optional.of(attr1));
            when(attributeRepository.findByIdAndCollectionId(a2, COL_ID)).thenReturn(Optional.of(attr2));
            when(attributeRepository.findByIdAndCollectionId(a3, COL_ID)).thenReturn(Optional.of(attr3));

            service.reorderAttributes(COL_ID, new ReorderAttributesRequest(List.of(
                    new ReorderAttributesRequest.Item(a1, 2),
                    new ReorderAttributesRequest.Item(a2, 0),
                    new ReorderAttributesRequest.Item(a3, 1)
            )));

            assertThat(attr1.getPosition()).isEqualTo(2);
            assertThat(attr2.getPosition()).isZero();
            assertThat(attr3.getPosition()).isEqualTo(1);
            verify(attributeRepository).save(attr1);
            verify(attributeRepository).save(attr2);
            verify(attributeRepository).save(attr3);
        }

        @Test
        void onSubcollection_reordersRootAttributes() {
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

    // Local import shortcut for Mockito.times
    private static org.mockito.verification.VerificationMode times(int n) {
        return org.mockito.Mockito.times(n);
    }
}
