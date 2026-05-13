package cz.artcollectionmanager.feature.account.dto;

import java.time.Instant;
import java.util.UUID;

public record MemberResponse(
        UUID userId,
        String firstName,
        String lastName,
        String email,
        String role,
        Instant joinedAt
) {}
