package cz.artcollectionmanager.feature.collection.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record UpdateAttributeRequest(
        @NotBlank String name,
        boolean required,
        @Valid List<AttributeOptionDto> options
) {}
