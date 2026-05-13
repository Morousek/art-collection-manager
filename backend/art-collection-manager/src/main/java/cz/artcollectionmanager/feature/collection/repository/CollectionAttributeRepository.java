package cz.artcollectionmanager.feature.collection.repository;

import cz.artcollectionmanager.feature.collection.model.CollectionAttribute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionAttributeRepository extends JpaRepository<CollectionAttribute, UUID> {

    List<CollectionAttribute> findByCollectionIdOrderByPosition(UUID collectionId);

    Optional<CollectionAttribute> findByIdAndCollectionId(UUID id, UUID collectionId);

    boolean existsByCollectionIdAndKey(UUID collectionId, String key);

    int countByCollectionId(UUID collectionId);

    void deleteByCollectionId(UUID collectionId);
}
