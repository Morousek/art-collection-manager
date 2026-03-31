package cz.artcollectionmanager.feature.item.dto;

import java.util.UUID;

/**
 * Parameters for the item search endpoint.
 * All fields are optional — null means "no filter applied".
 * New filters can be added here without changing the controller signature.
 */
public record ItemSearchParams(
        String query,
        UUID collectionId
) {
    public boolean hasQuery() {
        return query != null && !query.isBlank();
    }

    public String normalizedQuery() {
        return hasQuery() ? query.strip() : null;
    }
}
