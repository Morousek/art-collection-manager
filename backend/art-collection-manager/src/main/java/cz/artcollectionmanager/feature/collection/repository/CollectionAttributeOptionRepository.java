package cz.artcollectionmanager.feature.collection.repository;

import cz.artcollectionmanager.feature.collection.model.CollectionAttributeOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CollectionAttributeOptionRepository extends JpaRepository<CollectionAttributeOption, UUID> {

    List<CollectionAttributeOption> findByAttributeIdOrderByPosition(UUID attributeId);

    void deleteByAttributeId(UUID attributeId);
}
