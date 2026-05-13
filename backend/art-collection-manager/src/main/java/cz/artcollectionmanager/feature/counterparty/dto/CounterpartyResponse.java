package cz.artcollectionmanager.feature.counterparty.dto;

import cz.artcollectionmanager.feature.counterparty.model.CounterpartyType;

import java.time.Instant;
import java.util.UUID;

public record CounterpartyResponse(
        UUID id,
        String name,
        CounterpartyType type,
        String email,
        String phone,
        String note,
        Instant createdAt,
        Instant updatedAt
) {}
