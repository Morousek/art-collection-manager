package cz.artcollectionmanager.feature.creator.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.creator.dto.AddItemCreatorRequest;
import cz.artcollectionmanager.feature.creator.exception.CreatorNotFoundException;
import cz.artcollectionmanager.feature.creator.exception.ItemCreatorAlreadyExistsException;
import cz.artcollectionmanager.feature.creator.exception.ItemCreatorNotFoundException;
import cz.artcollectionmanager.feature.creator.mapper.CreatorMapper;
import cz.artcollectionmanager.feature.creator.model.Creator;
import cz.artcollectionmanager.feature.creator.model.CreatorType;
import cz.artcollectionmanager.feature.creator.model.ItemCreator;
import cz.artcollectionmanager.feature.creator.model.ItemCreatorId;
import cz.artcollectionmanager.feature.creator.repository.CreatorRepository;
import cz.artcollectionmanager.feature.creator.repository.ItemCreatorRepository;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemCreatorServiceTest {

    @Mock ItemCreatorRepository itemCreatorRepository;
    @Mock ItemRepository itemRepository;
    @Mock CreatorRepository creatorRepository;
    @Spy CreatorMapper mapper;
    @InjectMocks ItemCreatorService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID ITEM_ID = UUID.randomUUID();
    static final UUID CREATOR_ID = UUID.randomUUID();

    @BeforeEach void setTenant() { TenantContext.set(TENANT); }
    @AfterEach void clearTenant() { TenantContext.clear(); }

    private static Creator creator() {
        return Creator.builder()
                .id(CREATOR_ID)
                .organizationId(TENANT)
                .name("Picasso")
                .type(CreatorType.INDIVIDUAL)
                .build();
    }

    @Nested
    @DisplayName("add")
    class Add {

        @Test
        void persistsItemCreator_withCorrectRole() {
            when(itemRepository.existsByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(true);
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.of(creator()));
            when(itemCreatorRepository.existsById(any(ItemCreatorId.class))).thenReturn(false);
            when(itemRepository.getReferenceById(ITEM_ID)).thenReturn(Item.builder().id(ITEM_ID).build());
            ArgumentCaptor<ItemCreator> captor = ArgumentCaptor.forClass(ItemCreator.class);
            when(itemCreatorRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.add(ITEM_ID, new AddItemCreatorRequest(CREATOR_ID, "painter"));

            ItemCreator saved = captor.getValue();
            assertThat(saved.getRole()).isEqualTo("painter");
            assertThat(saved.getCreator().getId()).isEqualTo(CREATOR_ID);
            assertThat(saved.getId()).isEqualTo(new ItemCreatorId(ITEM_ID, CREATOR_ID));
        }

        @Test
        void persistsWithNullRole() {
            when(itemRepository.existsByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(true);
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.of(creator()));
            when(itemCreatorRepository.existsById(any(ItemCreatorId.class))).thenReturn(false);
            when(itemRepository.getReferenceById(ITEM_ID)).thenReturn(Item.builder().id(ITEM_ID).build());
            ArgumentCaptor<ItemCreator> captor = ArgumentCaptor.forClass(ItemCreator.class);
            when(itemCreatorRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.add(ITEM_ID, new AddItemCreatorRequest(CREATOR_ID, null));

            assertThat(captor.getValue().getRole()).isNull();
        }

        @Test
        void throwsItemNotFound_whenItemWrongTenant() {
            when(itemRepository.existsByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(false);

            assertThatThrownBy(() -> service.add(ITEM_ID, new AddItemCreatorRequest(CREATOR_ID, null)))
                    .isInstanceOf(ItemNotFoundException.class);
            verify(itemCreatorRepository, never()).save(any());
        }

        @Test
        void throwsCreatorNotFound_whenCreatorWrongTenant() {
            when(itemRepository.existsByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(true);
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.add(ITEM_ID, new AddItemCreatorRequest(CREATOR_ID, null)))
                    .isInstanceOf(CreatorNotFoundException.class);
            verify(itemCreatorRepository, never()).save(any());
        }

        @Test
        void throwsItemCreatorAlreadyExists_whenDuplicate() {
            when(itemRepository.existsByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(true);
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.of(creator()));
            when(itemCreatorRepository.existsById(new ItemCreatorId(ITEM_ID, CREATOR_ID))).thenReturn(true);

            assertThatThrownBy(() -> service.add(ITEM_ID, new AddItemCreatorRequest(CREATOR_ID, null)))
                    .isInstanceOf(ItemCreatorAlreadyExistsException.class);
            verify(itemCreatorRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("remove")
    class Remove {

        @Test
        void deletesAssociation() {
            when(itemRepository.existsByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(true);
            ItemCreatorId id = new ItemCreatorId(ITEM_ID, CREATOR_ID);
            when(itemCreatorRepository.existsById(id)).thenReturn(true);

            service.remove(ITEM_ID, CREATOR_ID);

            verify(itemCreatorRepository).deleteById(id);
        }

        @Test
        void throwsItemNotFound_whenItemWrongTenant() {
            when(itemRepository.existsByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(false);

            assertThatThrownBy(() -> service.remove(ITEM_ID, CREATOR_ID))
                    .isInstanceOf(ItemNotFoundException.class);
            verify(itemCreatorRepository, never()).deleteById(any());
        }

        @Test
        void throwsItemCreatorNotFound_whenAssociationMissing() {
            when(itemRepository.existsByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(true);
            when(itemCreatorRepository.existsById(new ItemCreatorId(ITEM_ID, CREATOR_ID))).thenReturn(false);

            assertThatThrownBy(() -> service.remove(ITEM_ID, CREATOR_ID))
                    .isInstanceOf(ItemCreatorNotFoundException.class);
            verify(itemCreatorRepository, never()).deleteById(any());
        }
    }

}
