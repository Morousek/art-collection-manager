package cz.artcollectionmanager.feature.collection.repository;

import cz.artcollectionmanager.feature.collection.model.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionRepository extends JpaRepository<Collection, UUID> {

    List<Collection> findByOrganizationId(UUID organizationId);

    Optional<Collection> findByIdAndOrganizationId(UUID id, UUID organizationId);

    List<Collection> findByParentId(UUID parentId);

    long countByParentId(UUID parentId);
}
