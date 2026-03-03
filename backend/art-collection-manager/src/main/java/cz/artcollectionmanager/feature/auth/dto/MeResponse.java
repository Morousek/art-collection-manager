package cz.artcollectionmanager.feature.auth.dto;

public record MeResponse(
        String firstName,
        String lastName,
        String email,
        String role,
        String organizationName
) {}
