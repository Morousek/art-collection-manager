package cz.artcollectionmanager.feature.auth.dto;

public record TokenPair(
        String accessToken,
        String refreshToken
) {}
