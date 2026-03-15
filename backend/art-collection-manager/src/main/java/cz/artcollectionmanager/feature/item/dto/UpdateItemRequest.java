package cz.artcollectionmanager.feature.item.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record UpdateItemRequest(
        @NotBlank String name,
        String inventoryNumber,
        Map<String, Object> customValues
) {}
