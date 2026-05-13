package cz.artcollectionmanager.feature.collection.repository;

import cz.artcollectionmanager.feature.collection.model.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionRepository extends JpaRepository<Collection, UUID> {

    /**
     * Returns all collections belonging to the given organization.
     */
    List<Collection> findByOrganizationId(UUID organizationId);

    /**
     * Returns the collection with the given ID, scoped to the specified organization.
     */
    Optional<Collection> findByIdAndOrganizationId(UUID id, UUID organizationId);

    /**
     * Returns all direct children of the given parent collection (non-recursive).
     */
    List<Collection> findByParentId(UUID parentId);

    /**
     * Counts the direct children of the given parent collection (non-recursive).
     */
    long countByParentId(UUID parentId);

    /**
     * Returns direct child counts for every collection in the organization in a single query.
     * Only counts immediate children — not recursive.
     * Each row contains [parent_id (UUID), child_count (Long)].
     */
    @Query("SELECT c.parent.id, COUNT(c) FROM Collection c WHERE c.organizationId = :orgId AND c.parent IS NOT NULL GROUP BY c.parent.id")
    List<Object[]> countChildrenByOrganizationId(@Param("orgId") UUID orgId);
}
