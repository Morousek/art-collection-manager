package cz.artcollectionmanager.feature.document.repository;

import cz.artcollectionmanager.feature.document.model.ItemDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemDocumentRepository extends JpaRepository<ItemDocument, UUID> {

    List<ItemDocument> findByItemIdAndOrganizationIdOrderByCreatedAtDesc(UUID itemId, UUID organizationId);

    List<ItemDocument> findByItemIdAndOrganizationId(UUID itemId, UUID organizationId);

    Optional<ItemDocument> findByIdAndItemIdAndOrganizationId(UUID id, UUID itemId, UUID organizationId);
}
