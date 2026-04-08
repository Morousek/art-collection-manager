package cz.artcollectionmanager.feature.counterparty.dto;

import cz.artcollectionmanager.feature.counterparty.model.CounterpartyType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateCounterpartyRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull CounterpartyType type,
        String email,
        String phone,
        String note
) {}
