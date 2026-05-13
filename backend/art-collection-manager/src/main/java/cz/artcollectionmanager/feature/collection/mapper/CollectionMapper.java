package cz.artcollectionmanager.feature.collection.mapper;

import cz.artcollectionmanager.feature.collection.dto.AttributeOptionDto;
import cz.artcollectionmanager.feature.collection.dto.CollectionAttributeResponse;
import cz.artcollectionmanager.feature.collection.dto.CollectionResponse;
import cz.artcollectionmanager.feature.collection.model.Collection;
import cz.artcollectionmanager.feature.collection.model.CollectionAttribute;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CollectionMapper {

    public CollectionResponse toResponse(Collection c, long itemCount, long childCount) {
        return new CollectionResponse(
                c.getId(),
                c.getName(),
                c.getDescription(),
                c.getType(),
                c.getParent() != null ? c.getParent().getId() : null,
                c.getParent() != null ? c.getParent().getName() : null,
                c.getRootCollectionId(),
                childCount,
                itemCount,
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    public CollectionAttributeResponse toAttributeResponse(CollectionAttribute a, List<AttributeOptionDto> options) {
        return new CollectionAttributeResponse(
                a.getId(),
                a.getName(),
                a.getKey(),
                a.getDataType(),
                a.isRequired(),
                a.getPosition(),
                a.isSystem(),
                a.getSection(),
                options
        );
    }
}
