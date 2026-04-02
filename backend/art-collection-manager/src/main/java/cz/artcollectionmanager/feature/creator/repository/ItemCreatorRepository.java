package cz.artcollectionmanager.feature.creator.repository;

import cz.artcollectionmanager.feature.creator.model.ItemCreator;
import cz.artcollectionmanager.feature.creator.model.ItemCreatorId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ItemCreatorRepository extends JpaRepository<ItemCreator, ItemCreatorId> {
    List<ItemCreator> findByCreatorId(UUID creatorId);
    void deleteByItemId(UUID itemId);

    @Query("SELECT ic FROM ItemCreator ic JOIN FETCH ic.creator WHERE ic.id.itemId = :itemId")
    List<ItemCreator> findByItemIdWithCreator(@Param("itemId") UUID itemId);

    @Query("SELECT ic FROM ItemCreator ic JOIN FETCH ic.creator WHERE ic.id.itemId IN :itemIds")
    List<ItemCreator> findAllByItemIdsWithCreators(@Param("itemIds") Collection<UUID> itemIds);
}
