package cz.artcollectionmanager.feature.item.repository;

import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemPhotoRepository extends JpaRepository<ItemPhoto, UUID> {

    /**
     * Returns all photos for the given item ordered by position ascending.
     */
    List<ItemPhoto> findByItemIdAndOrganizationIdOrderByPosition(UUID itemId, UUID organizationId);

    List<ItemPhoto> findByItemIdAndOrganizationId(UUID itemId, UUID organizationId);

    /**
     * Returns a single photo scoped to the given item and organization.
     */
    Optional<ItemPhoto> findByIdAndItemIdAndOrganizationId(UUID id, UUID itemId, UUID organizationId);

    /**
     * Returns the highest position value for the given item, or null if no photos exist.
     * Used to append new photos at the end of the gallery.
     */
    @Query("SELECT MAX(p.position) FROM ItemPhoto p WHERE p.item.id = :itemId")
    Integer findMaxPositionByItemId(@Param("itemId") UUID itemId);

    /**
     * Returns the main photo (position = 0) for each of the given item IDs.
     * Used to populate thumbnail URLs in list responses without N+1 queries.
     */
    @Query("SELECT p FROM ItemPhoto p WHERE p.item.id IN :itemIds AND p.position = 0")
    List<ItemPhoto> findMainPhotosByItemIds(@Param("itemIds") List<UUID> itemIds);
}
