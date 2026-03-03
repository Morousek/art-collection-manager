package cz.artcollectionmanager.feature.auth.provider;

import java.util.UUID;

public record AccessTokenClaims(
        UUID userId,
        UUID organizationId,
        String role
) {}
