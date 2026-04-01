package cz.artcollectionmanager.feature.creator.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.creator.dto.AddItemCreatorRequest;
import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;
import cz.artcollectionmanager.feature.creator.exception.CreatorNotFoundException;
import cz.artcollectionmanager.feature.creator.exception.ItemCreatorAlreadyExistsException;
import cz.artcollectionmanager.feature.creator.exception.ItemCreatorNotFoundException;
import cz.artcollectionmanager.feature.creator.mapper.CreatorMapper;
import cz.artcollectionmanager.feature.creator.model.Creator;
import cz.artcollectionmanager.feature.creator.model.ItemCreator;
import cz.artcollectionmanager.feature.creator.model.ItemCreatorId;
import cz.artcollectionmanager.feature.creator.repository.CreatorRepository;
import cz.artcollectionmanager.feature.creator.repository.ItemCreatorRepository;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Manages creator assignments to items.
 * All operations are scoped to the current tenant via {@link cz.artcollectionmanager.common.tenant.TenantContext}.
 */
@Service
@RequiredArgsConstructor
public class ItemCreatorService {

    private final ItemCreatorRepository itemCreatorRepository;
    private final ItemRepository itemRepository;
    private final CreatorRepository creatorRepository;
    private final CreatorMapper creatorMapper;

    @Transactional(readOnly = true)
    public List<ItemCreatorResponse> getAll(UUID itemId) {
        validateItemExists(itemId);
        return itemCreatorRepository.findByItemIdWithCreator(itemId).stream()
                .map(creatorMapper::toItemCreatorResponse)
                .toList();
    }

    @Transactional
    public ItemCreatorResponse add(UUID itemId, AddItemCreatorRequest request) {
        validateItemExists(itemId);
        Creator creator = creatorRepository.findByIdAndOrganizationId(request.creatorId(), TenantContext.get())
                .orElseThrow(CreatorNotFoundException::new);

        ItemCreatorId id = new ItemCreatorId(itemId, creator.getId());
        if (itemCreatorRepository.existsById(id)) {
            throw new ItemCreatorAlreadyExistsException();
        }

        ItemCreator itemCreator = ItemCreator.builder()
                .id(id)
                .item(itemRepository.getReferenceById(itemId))
                .creator(creator)
                .role(request.role())
                .build();

        return creatorMapper.toItemCreatorResponse(itemCreatorRepository.save(itemCreator));
    }

    @Transactional
    public void remove(UUID itemId, UUID creatorId) {
        validateItemExists(itemId);
        ItemCreatorId id = new ItemCreatorId(itemId, creatorId);
        if (!itemCreatorRepository.existsById(id)) {
            throw new ItemCreatorNotFoundException();
        }
        itemCreatorRepository.deleteById(id);
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private void validateItemExists(UUID itemId) {
        if (!itemRepository.existsByIdAndOrganizationId(itemId, TenantContext.get())) {
            throw new ItemNotFoundException();
        }
    }
}
