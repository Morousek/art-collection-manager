package cz.artcollectionmanager.feature.collection.dto;

import cz.artcollectionmanager.feature.collection.model.AttributeDataType;

import java.util.List;
import java.util.UUID;

public record CollectionAttributeResponse(
        UUID id,
        String name,
        String key,
        AttributeDataType dataType,
        boolean required,
        int position,
        boolean system,
        List<AttributeOptionDto> options
) {}
