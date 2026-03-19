package cz.artcollectionmanager.feature.item.dto;

import java.util.List;

public record TransferItemResponse(
        List<String> warnings
) {}
