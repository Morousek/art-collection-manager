package cz.artcollectionmanager.feature.collection.dto;

import cz.artcollectionmanager.feature.collection.model.AttributeDataType;
import cz.artcollectionmanager.feature.collection.model.AttributeSection;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateAttributeRequest(
        @NotBlank String name,
        @NotNull AttributeDataType dataType,
        boolean required,
        @Valid List<AttributeOptionDto> options,
        AttributeSection section
) {}
