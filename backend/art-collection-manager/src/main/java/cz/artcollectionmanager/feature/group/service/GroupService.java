package cz.artcollectionmanager.feature.group.service;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.group.dto.*;
import cz.artcollectionmanager.feature.group.exception.GroupNotFoundException;
import cz.artcollectionmanager.feature.group.exception.ItemAlreadyInGroupException;
import cz.artcollectionmanager.feature.group.model.Group;
import cz.artcollectionmanager.feature.group.model.GroupItem;
import cz.artcollectionmanager.feature.group.model.GroupItemId;
import cz.artcollectionmanager.feature.group.repository.GroupItemRepository;
import cz.artcollectionmanager.feature.group.repository.GroupRepository;
import cz.artcollectionmanager.feature.item.dto.ItemListItemResponse;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.repository.ItemPhotoRepository;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import cz.artcollectionmanager.feature.item.service.ItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Manages item groups within the current tenant.
 * All operations are scoped to the current tenant via {@link TenantContext}.
 */
@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupItemRepository groupItemRepository;
    private final ItemRepository itemRepository;
    private final ItemPhotoRepository photoRepository;

    // ── Queries ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public PageResponse<GroupResponse> getAll(Pageable pageable) {
        UUID orgId = TenantContext.get();
        Page<Group> page = groupRepository.findByOrganizationId(orgId, pageable);
        Map<UUID, Long> itemCounts = page.getContent().stream()
                .collect(Collectors.toMap(
                        Group::getId,
                        g -> groupItemRepository.countByGroupId(g.getId())
                ));
        return PageResponse.of(page.map(g -> toResponse(g, itemCounts.getOrDefault(g.getId(), 0L))));
    }

    @Transactional(readOnly = true)
    public GroupResponse getById(UUID id) {
        Group group = findGroup(id);
        long itemCount = groupItemRepository.countByGroupId(group.getId());
        return toResponse(group, itemCount);
    }

    @Transactional(readOnly = true)
    public PageResponse<ItemListItemResponse> getItems(UUID groupId, Pageable pageable) {
        findGroup(groupId);
        Page<GroupItem> page = groupItemRepository.findByGroupId(groupId, pageable);
        List<Item> items = page.getContent().stream().map(GroupItem::getItem).toList();
        Map<UUID, ItemListItemResponse.MainPhotoSummary> mainPhotos = loadMainPhotos(items);
        return PageResponse.of(page.map(gi -> toItemListResponse(gi.getItem(), mainPhotos)));
    }

    @Transactional(readOnly = true)
    public List<GroupSummaryResponse> getGroupsForItem(UUID itemId) {
        return groupItemRepository.findGroupsByItemId(itemId).stream()
                .map(row -> new GroupSummaryResponse((UUID) row[0], (String) row[1]))
                .toList();
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    @Transactional
    public GroupResponse create(CreateGroupRequest request) {
        Group group = Group.builder()
                .organizationId(TenantContext.get())
                .name(request.name())
                .description(request.description())
                .build();
        return toResponse(groupRepository.save(group), 0L);
    }

    @Transactional
    public GroupResponse update(UUID id, UpdateGroupRequest request) {
        Group group = findGroup(id);
        group.setName(request.name());
        group.setDescription(request.description());
        long itemCount = groupItemRepository.countByGroupId(group.getId());
        return toResponse(groupRepository.save(group), itemCount);
    }

    @Transactional
    public void delete(UUID id) {
        groupRepository.delete(findGroup(id));
    }

    @Transactional
    public void addItem(UUID groupId, AddItemToGroupRequest request) {
        findGroup(groupId);
        Item item = findItem(request.itemId());
        GroupItemId key = new GroupItemId(groupId, item.getId());
        if (groupItemRepository.existsById(key)) {
            throw new ItemAlreadyInGroupException();
        }
        Group groupRef = groupRepository.getReferenceById(groupId);
        groupItemRepository.save(new GroupItem(key, groupRef, item));
    }

    @Transactional
    public void removeItem(UUID groupId, UUID itemId) {
        findGroup(groupId);
        groupItemRepository.deleteById(new GroupItemId(groupId, itemId));
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private Group findGroup(UUID id) {
        return groupRepository.findByIdAndOrganizationId(id, TenantContext.get())
                .orElseThrow(GroupNotFoundException::new);
    }

    private Item findItem(UUID id) {
        return itemRepository.findByIdAndOrganizationId(id, TenantContext.get())
                .orElseThrow(ItemNotFoundException::new);
    }

    private GroupResponse toResponse(Group group, long itemCount) {
        return new GroupResponse(
                group.getId(),
                group.getName(),
                group.getDescription(),
                itemCount,
                group.getCreatedAt(),
                group.getUpdatedAt()
        );
    }

    private Map<UUID, ItemListItemResponse.MainPhotoSummary> loadMainPhotos(List<Item> items) {
        if (items.isEmpty()) return Map.of();
        List<UUID> itemIds = items.stream().map(Item::getId).toList();
        return photoRepository.findMainPhotosByItemIds(itemIds).stream()
                .collect(Collectors.toMap(
                        p -> p.getItemId(),
                        p -> new ItemListItemResponse.MainPhotoSummary(p.getId(), p.getVariants())
                ));
    }

    private ItemListItemResponse toItemListResponse(Item item, Map<UUID, ItemListItemResponse.MainPhotoSummary> mainPhotos) {
        return new ItemListItemResponse(
                item.getId(),
                item.getName(),
                item.getInventoryNumber(),
                item.getCreatedAt(),
                item.getCollection().getId(),
                item.getCollection().getName(),
                mainPhotos.get(item.getId())
        );
    }
}
