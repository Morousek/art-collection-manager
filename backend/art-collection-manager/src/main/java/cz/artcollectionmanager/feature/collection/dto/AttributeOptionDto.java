package cz.artcollectionmanager.feature.collection.dto;

import jakarta.validation.constraints.NotBlank;

public record AttributeOptionDto(
        @NotBlank String label,
        @NotBlank String value
) {}
