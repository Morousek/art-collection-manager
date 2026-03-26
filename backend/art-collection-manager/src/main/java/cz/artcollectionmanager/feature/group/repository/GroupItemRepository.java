package cz.artcollectionmanager.feature.group.repository;

import cz.artcollectionmanager.feature.group.model.GroupItem;
import cz.artcollectionmanager.feature.group.model.GroupItemId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface GroupItemRepository extends JpaRepository<GroupItem, GroupItemId> {

    Page<GroupItem> findByGroupId(UUID groupId, Pageable pageable);

    boolean existsById(GroupItemId id);

    /**
     * Returns lightweight group summaries for a given item.
     * Each row: [group_id (UUID), group_name (String)].
     */
    @Query("SELECT gi.group.id, gi.group.name FROM GroupItem gi WHERE gi.item.id = :itemId")
    List<Object[]> findGroupsByItemId(@Param("itemId") UUID itemId);

    long countByGroupId(UUID groupId);
}
