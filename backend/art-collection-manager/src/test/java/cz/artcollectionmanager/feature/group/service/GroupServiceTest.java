package cz.artcollectionmanager.feature.group.service;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.creator.repository.ItemCreatorRepository;
import cz.artcollectionmanager.feature.group.dto.AddItemToGroupRequest;
import cz.artcollectionmanager.feature.group.dto.CreateGroupRequest;
import cz.artcollectionmanager.feature.group.dto.GroupResponse;
import cz.artcollectionmanager.feature.group.dto.UpdateGroupRequest;
import cz.artcollectionmanager.feature.group.exception.GroupNotFoundException;
import cz.artcollectionmanager.feature.group.exception.ItemAlreadyInGroupException;
import cz.artcollectionmanager.feature.group.mapper.GroupMapper;
import cz.artcollectionmanager.feature.group.model.Group;
import cz.artcollectionmanager.feature.group.model.GroupItem;
import cz.artcollectionmanager.feature.group.model.GroupItemId;
import cz.artcollectionmanager.feature.group.repository.GroupItemRepository;
import cz.artcollectionmanager.feature.group.repository.GroupRepository;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.mapper.ItemMapper;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.repository.ItemPhotoRepository;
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
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock GroupRepository groupRepository;
    @Mock GroupItemRepository groupItemRepository;
    @Mock ItemRepository itemRepository;
    @Mock ItemPhotoRepository photoRepository;
    @Mock ItemCreatorRepository itemCreatorRepository;
    @Mock GroupMapper groupMapper;
    @Mock ItemMapper itemMapper;
    @InjectMocks GroupService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID GROUP_ID = UUID.randomUUID();
    static final UUID ITEM_ID = UUID.randomUUID();

    @BeforeEach void setTenant() { TenantContext.set(TENANT); }
    @AfterEach void clearTenant() { TenantContext.clear(); }

    private static Group group(UUID id) {
        return Group.builder().id(id).organizationId(TENANT).name("Skupina").build();
    }

    @Nested
    @DisplayName("getAll")
    class GetAll {

        @Test
        void returnsPageWithItemCounts() {
            Pageable pageable = PageRequest.of(0, 20);
            Group g = group(GROUP_ID);
            when(groupRepository.findByOrganizationId(TENANT, pageable))
                    .thenReturn(new PageImpl<>(List.of(g), pageable, 1));
            when(groupItemRepository.countByGroupIds(List.of(GROUP_ID)))
                    .thenReturn(List.<Object[]>of(new Object[]{GROUP_ID, 7L}));
            when(groupMapper.toResponse(g, 7L)).thenReturn(
                    new GroupResponse(GROUP_ID, "Skupina", null, 7L, null, null));

            PageResponse<GroupResponse> result = service.getAll(pageable);

            assertThat(result.content()).hasSize(1);
            assertThat(result.content().getFirst().itemCount()).isEqualTo(7L);
        }

        @Test
        void usesZeroCount_whenGroupHasNoItems() {
            Pageable pageable = PageRequest.of(0, 20);
            Group g = group(GROUP_ID);
            when(groupRepository.findByOrganizationId(TENANT, pageable))
                    .thenReturn(new PageImpl<>(List.of(g), pageable, 1));
            when(groupItemRepository.countByGroupIds(List.of(GROUP_ID))).thenReturn(List.of());
            when(groupMapper.toResponse(g, 0L)).thenReturn(
                    new GroupResponse(GROUP_ID, "Skupina", null, 0L, null, null));

            service.getAll(pageable);

            verify(groupMapper).toResponse(g, 0L);
        }
    }

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returnsResponse_withItemCount() {
            Group g = group(GROUP_ID);
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.of(g));
            when(groupItemRepository.countByGroupId(GROUP_ID)).thenReturn(3L);

            service.getById(GROUP_ID);

            verify(groupMapper).toResponse(g, 3L);
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(GROUP_ID))
                    .isInstanceOf(GroupNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("getItems")
    class GetItems {

        @Test
        void emptyResults_skipBatchQueries() {
            Pageable pageable = PageRequest.of(0, 20);
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.of(group(GROUP_ID)));
            when(groupItemRepository.findItemsByGroupId(GROUP_ID, pageable)).thenReturn(Page.empty(pageable));

            service.getItems(GROUP_ID, pageable);

            verify(photoRepository, never()).findMainPhotosByItemIds(anyList());
            verify(itemCreatorRepository, never()).findAllByItemIdsWithCreators(anyList());
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getItems(GROUP_ID, PageRequest.of(0, 20)))
                    .isInstanceOf(GroupNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void persistsGroup_withTenantAndName() {
            ArgumentCaptor<Group> captor = ArgumentCaptor.forClass(Group.class);
            when(groupRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.create(new CreateGroupRequest("Nová skupina", "Popis"));

            Group saved = captor.getValue();
            assertThat(saved.getOrganizationId()).isEqualTo(TENANT);
            assertThat(saved.getName()).isEqualTo("Nová skupina");
            assertThat(saved.getDescription()).isEqualTo("Popis");
        }

        @Test
        void mapperReceivesZeroItemCount() {
            Group g = group(GROUP_ID);
            when(groupRepository.save(any(Group.class))).thenReturn(g);

            service.create(new CreateGroupRequest("X", null));

            verify(groupMapper).toResponse(g, 0L);
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        void updatesNameAndDescription_keepsItemCount() {
            Group g = group(GROUP_ID);
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.of(g));
            when(groupItemRepository.countByGroupId(GROUP_ID)).thenReturn(5L);
            when(groupRepository.save(g)).thenReturn(g);

            service.update(GROUP_ID, new UpdateGroupRequest("Renamed", "New desc"));

            assertThat(g.getName()).isEqualTo("Renamed");
            assertThat(g.getDescription()).isEqualTo("New desc");
            verify(groupMapper).toResponse(g, 5L);
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(GROUP_ID, new UpdateGroupRequest("X", null)))
                    .isInstanceOf(GroupNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void deletesGroup() {
            Group g = group(GROUP_ID);
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.of(g));

            service.delete(GROUP_ID);

            verify(groupRepository).delete(g);
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(GROUP_ID))
                    .isInstanceOf(GroupNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("addItem")
    class AddItem {

        @Test
        void addsItem_whenNotInGroup() {
            Group g = group(GROUP_ID);
            Item item = Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").build();
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.of(g));
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(groupItemRepository.existsById(new GroupItemId(GROUP_ID, ITEM_ID))).thenReturn(false);
            when(groupRepository.getReferenceById(GROUP_ID)).thenReturn(g);

            service.addItem(GROUP_ID, new AddItemToGroupRequest(ITEM_ID));

            verify(groupItemRepository).save(any(GroupItem.class));
        }

        @Test
        void throwsItemAlreadyInGroup_whenDuplicate() {
            Group g = group(GROUP_ID);
            Item item = Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").build();
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.of(g));
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item));
            when(groupItemRepository.existsById(new GroupItemId(GROUP_ID, ITEM_ID))).thenReturn(true);

            assertThatThrownBy(() -> service.addItem(GROUP_ID, new AddItemToGroupRequest(ITEM_ID)))
                    .isInstanceOf(ItemAlreadyInGroupException.class);
            verify(groupItemRepository, never()).save(any());
        }

        @Test
        void throwsGroupNotFound_whenWrongTenant() {
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.addItem(GROUP_ID, new AddItemToGroupRequest(ITEM_ID)))
                    .isInstanceOf(GroupNotFoundException.class);
        }

        @Test
        void throwsItemNotFound_whenItemWrongTenant() {
            Group g = group(GROUP_ID);
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.of(g));
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.addItem(GROUP_ID, new AddItemToGroupRequest(ITEM_ID)))
                    .isInstanceOf(ItemNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("removeItem")
    class RemoveItem {

        @Test
        void removesByCompositeId() {
            Group g = group(GROUP_ID);
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.of(g));

            service.removeItem(GROUP_ID, ITEM_ID);

            verify(groupItemRepository).deleteById(new GroupItemId(GROUP_ID, ITEM_ID));
        }

        @Test
        void throwsGroupNotFound_whenWrongTenant() {
            when(groupRepository.findByIdAndOrganizationId(GROUP_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.removeItem(GROUP_ID, ITEM_ID))
                    .isInstanceOf(GroupNotFoundException.class);
        }
    }
}
