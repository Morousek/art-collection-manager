package cz.artcollectionmanager.feature.group.repository;

import cz.artcollectionmanager.feature.group.model.GroupItem;
import cz.artcollectionmanager.feature.group.model.GroupItemId;
import cz.artcollectionmanager.feature.item.model.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface GroupItemRepository extends JpaRepository<GroupItem, GroupItemId> {

    boolean existsById(GroupItemId id);

    long countByGroupId(UUID groupId);

    /**
     * Returns items in a group with their collection eagerly fetched to avoid N+1.
     */
    @Query(
            value = "SELECT i FROM GroupItem gi JOIN gi.item i JOIN FETCH i.collection WHERE gi.group.id = :groupId",
            countQuery = "SELECT COUNT(gi) FROM GroupItem gi WHERE gi.group.id = :groupId"
    )
    Page<Item> findItemsByGroupId(@Param("groupId") UUID groupId, Pageable pageable);

    /**
     * Returns item counts per group for the given group IDs in a single query.
     * Each row: [group_id (UUID), count (Long)].
     */
    @Query("SELECT gi.group.id, COUNT(gi) FROM GroupItem gi WHERE gi.group.id IN :groupIds GROUP BY gi.group.id")
    List<Object[]> countByGroupIds(@Param("groupIds") List<UUID> groupIds);

    /**
     * Returns lightweight group summaries for a given item.
     * Each row: [group_id (UUID), group_name (String)].
     */
    @Query("SELECT gi.group.id, gi.group.name FROM GroupItem gi WHERE gi.item.id = :itemId")
    List<Object[]> findGroupsByItemId(@Param("itemId") UUID itemId);
}
