package cz.artcollectionmanager.feature.counterparty.dto;

import cz.artcollectionmanager.feature.counterparty.model.CounterpartyType;

import java.util.UUID;

public record CounterpartySummaryResponse(
        UUID id,
        String name,
        CounterpartyType type
) {}
