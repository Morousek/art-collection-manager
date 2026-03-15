package cz.artcollectionmanager.feature.item.repository;

import cz.artcollectionmanager.feature.item.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemRepository extends JpaRepository<Item, UUID> {

    List<Item> findByCollectionIdAndOrganizationId(UUID collectionId, UUID organizationId);

    Optional<Item> findByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsByCollectionIdIn(Collection<UUID> collectionIds);

    boolean existsByOrganizationIdAndInventoryNumberAndIdNot(UUID organizationId, String inventoryNumber, UUID excludeId);

    long countByOrganizationId(UUID organizationId);

    long countByCollectionId(UUID collectionId);
}
