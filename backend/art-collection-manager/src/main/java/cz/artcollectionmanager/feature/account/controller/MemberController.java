package cz.artcollectionmanager.feature.account.controller;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.account.dto.InviteRequest;
import cz.artcollectionmanager.feature.account.dto.MemberResponse;
import cz.artcollectionmanager.feature.account.dto.PendingInvitationResponse;
import cz.artcollectionmanager.feature.account.dto.UpdateMemberRoleRequest;
import cz.artcollectionmanager.feature.account.service.InvitationService;
import cz.artcollectionmanager.feature.account.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/members")
@RequiredArgsConstructor
@Tag(name = "Members", description = "Organization member management")
public class MemberController {

    private final OrganizationService organizationService;
    private final InvitationService invitationService;

    @GetMapping
    @Operation(summary = "List all members of the current organization")
    public ResponseEntity<List<MemberResponse>> getMembers() {
        return ResponseEntity.ok(organizationService.getMembers(TenantContext.get()));
    }

    @PostMapping("/invite")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Invite a user to the organization (admin only)")
    public ResponseEntity<Void> invite(
            @Valid @RequestBody InviteRequest request,
            Authentication authentication
    ) {
        UUID inviterUserId = (UUID) authentication.getPrincipal();
        organizationService.inviteOrAddMember(request.email(), TenantContext.get(), request.role(), inviterUserId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

    @PatchMapping("/{userId}/role")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update member role (admin only)")
    public ResponseEntity<Void> updateRole(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateMemberRoleRequest request
    ) {
        organizationService.updateMemberRole(TenantContext.get(), userId, request.role());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Remove a member from the organization (admin only)")
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID userId,
            Authentication authentication
    ) {
        UUID requestingUserId = (UUID) authentication.getPrincipal();
        organizationService.removeMember(TenantContext.get(), userId, requestingUserId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/invitations")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List pending invitations for the current organization (admin only)")
    public ResponseEntity<List<PendingInvitationResponse>> getPendingInvitations() {
        return ResponseEntity.ok(invitationService.getPending(TenantContext.get()));
    }

    @DeleteMapping("/invitations/{invitationId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cancel a pending invitation (admin only)")
    public ResponseEntity<Void> cancelInvitation(@PathVariable UUID invitationId) {
        invitationService.cancel(invitationId, TenantContext.get());
        return ResponseEntity.noContent().build();
    }
}
