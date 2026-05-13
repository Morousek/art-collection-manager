package cz.artcollectionmanager.feature.account.dto;

import cz.artcollectionmanager.feature.account.model.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequest(
        @NotNull
        Role role
) {}
