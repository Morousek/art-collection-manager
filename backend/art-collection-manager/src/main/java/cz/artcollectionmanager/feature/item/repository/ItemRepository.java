package cz.artcollectionmanager.feature.item.repository;

import cz.artcollectionmanager.feature.item.model.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemRepository extends JpaRepository<Item, UUID> {

    /**
     * Returns all items directly in the given collection (non-recursive) for the specified organization.
     */
    List<Item> findByCollectionIdAndOrganizationId(UUID collectionId, UUID organizationId);

    /**
     * Paginated version — returns items directly in the given collection, ordered by the given pageable.
     * Spring Data generates the COUNT query automatically from the method signature.
     */
    Page<Item> findByCollectionIdAndOrganizationId(UUID collectionId, UUID organizationId, Pageable pageable);

    /**
     * Recursively fetches all items in the given collection and all its descendants.
     * Results are ordered by creation date descending.
     */
    @Query(value = """
            WITH RECURSIVE subtree AS (
                SELECT id FROM collection WHERE id = :collectionId
                UNION ALL
                SELECT c.id FROM collection c
                INNER JOIN subtree s ON c.parent_id = s.id
            )
            SELECT i.* FROM item i
            WHERE i.collection_id IN (SELECT id FROM subtree)
              AND i.organization_id = :orgId
            ORDER BY i.created_at DESC
            """, nativeQuery = true)
    List<Item> findByCollectionIdRecursive(@Param("collectionId") UUID collectionId,
                                           @Param("orgId") UUID orgId);

    /**
     * Paginated recursive fetch. Spring cannot derive the COUNT query from a native CTE,
     * so it must be provided explicitly via {@code countQuery}.
     */
    @Query(
            value = """
                    WITH RECURSIVE subtree AS (
                        SELECT id FROM collection WHERE id = :collectionId
                        UNION ALL
                        SELECT c.id FROM collection c
                        INNER JOIN subtree s ON c.parent_id = s.id
                    )
                    SELECT i.* FROM item i
                    WHERE i.collection_id IN (SELECT id FROM subtree)
                      AND i.organization_id = :orgId
                    ORDER BY i.created_at DESC
                    """,
            countQuery = """
                    WITH RECURSIVE subtree AS (
                        SELECT id FROM collection WHERE id = :collectionId
                        UNION ALL
                        SELECT c.id FROM collection c
                        INNER JOIN subtree s ON c.parent_id = s.id
                    )
                    SELECT COUNT(i.id) FROM item i
                    WHERE i.collection_id IN (SELECT id FROM subtree)
                      AND i.organization_id = :orgId
                    """,
            nativeQuery = true
    )
    Page<Item> findByCollectionIdRecursive(@Param("collectionId") UUID collectionId,
                                           @Param("orgId") UUID orgId,
                                           Pageable pageable);

    /**
     * Returns recursive item counts for every collection in the organization in a single query.
     * Each count includes items in the collection itself and all its descendants.
     * Each row contains [collection_id (UUID), item_count (Long)].
     */
    @Query(value = """
            WITH RECURSIVE subtrees AS (
                SELECT id AS root_id, id AS node_id
                FROM collection
                WHERE organization_id = :orgId
                UNION ALL
                SELECT s.root_id, c.id
                FROM collection c
                INNER JOIN subtrees s ON c.parent_id = s.node_id
            )
            SELECT s.root_id AS collection_id, COUNT(i.id) AS item_count
            FROM subtrees s
            LEFT JOIN item i ON i.collection_id = s.node_id
            GROUP BY s.root_id
            """, nativeQuery = true)
    List<Object[]> countItemsRecursiveByOrganizationId(@Param("orgId") UUID orgId);

    /**
     * Recursively counts all items in the given collection and all its descendants (recursive).
     */
    @Query(value = """
            WITH RECURSIVE subtree AS (
                SELECT id FROM collection WHERE id = :collectionId
                UNION ALL
                SELECT c.id FROM collection c
                INNER JOIN subtree s ON c.parent_id = s.id
            )
            SELECT COUNT(i.id) FROM item i
            WHERE i.collection_id IN (SELECT id FROM subtree)
              AND i.organization_id = :orgId
            """, nativeQuery = true)
    long countByCollectionIdRecursive(@Param("collectionId") UUID collectionId,
                                      @Param("orgId") UUID orgId);

    /**
     * Returns all items across all collections for the given organization,
     * ordered by creation date descending. Used for the global items overview.
     */
    List<Item> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    /**
     * Paginated version of the global items overview.
     * Spring Data generates the COUNT query automatically.
     */
    Page<Item> findByOrganizationId(UUID organizationId, Pageable pageable);

    /**
     * Returns the item with the given ID, scoped to the specified organization.
     */
    Optional<Item> findByIdAndOrganizationId(UUID id, UUID organizationId);

    /**
     * Returns {@code true} if any item belongs to one of the given collection IDs (non-recursive).
     */
    boolean existsByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsByCollectionIdIn(Collection<UUID> collectionIds);

    /**
     * Returns {@code true} if the inventory number is already used by another item in the organization.
     * The item identified by {@code excludeId} is excluded from the check (used for update validation).
     */
    boolean existsByOrganizationIdAndInventoryNumberAndIdNot(UUID organizationId, String inventoryNumber, UUID excludeId);

    /**
     * Counts all items in the organization (non-recursive, across all collections).
     */
    long countByOrganizationId(UUID organizationId);

    /**
     * Returns the highest numeric suffix used in inventory numbers for the given year prefix.
     */
    @Query(value = """
            SELECT COALESCE(MAX(CAST(substring(i.inventory_number from '^[0-9]{4}-([0-9]+)$') AS integer)), 0)
            FROM item i
            WHERE i.organization_id = :orgId
              AND i.inventory_number LIKE CONCAT(:yearPrefix, '%')
              AND i.inventory_number ~ CONCAT('^', :yearPrefix, '[0-9]+$')
            """, nativeQuery = true)
    int findMaxInventorySequenceForYear(@Param("orgId") UUID orgId, @Param("yearPrefix") String yearPrefix);

    /**
     * Counts items directly in the given collection (non-recursive).
     */
    long countByCollectionId(UUID collectionId);

    /**
     * Returns up to 5 items matching the query, ordered by similarity score.
     * Used for the global search suggest dropdown.
     */
    @Query(value = """
            SELECT i.* FROM item i
            WHERE i.organization_id = :orgId
              AND (
                f_unaccent(lower(i.name)) % f_unaccent(lower(:query))
                OR f_unaccent(lower(i.name)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
                OR f_unaccent(lower(i.inventory_number)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
              )
            ORDER BY similarity(f_unaccent(lower(i.name)), f_unaccent(lower(:query))) DESC
            LIMIT 5
            """, nativeQuery = true)
    List<Item> suggest(@Param("orgId") UUID orgId, @Param("query") String query);

    /**
     * Paginated search by name or inventory number.
     * When query is null, returns all items ordered by creation date.
     * When query is provided, results are ordered by similarity score descending.
     */
    @Query(
            value = """
                    SELECT i.* FROM item i
                    WHERE i.organization_id = :orgId
                      AND (
                        :query IS NULL
                        OR f_unaccent(lower(i.name)) % f_unaccent(lower(:query))
                        OR f_unaccent(lower(i.name)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
                        OR f_unaccent(lower(i.inventory_number)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
                      )
                    ORDER BY
                      CASE WHEN :query IS NOT NULL
                           THEN similarity(f_unaccent(lower(i.name)), f_unaccent(lower(:query)))
                      END DESC NULLS LAST,
                      i.created_at DESC
                    """,
            countQuery = """
                    SELECT COUNT(i.id) FROM item i
                    WHERE i.organization_id = :orgId
                      AND (
                        :query IS NULL
                        OR f_unaccent(lower(i.name)) % f_unaccent(lower(:query))
                        OR f_unaccent(lower(i.name)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
                        OR f_unaccent(lower(i.inventory_number)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
                      )
                    """,
            nativeQuery = true
    )
    Page<Item> search(@Param("orgId") UUID orgId, @Param("query") String query, Pageable pageable);
}
