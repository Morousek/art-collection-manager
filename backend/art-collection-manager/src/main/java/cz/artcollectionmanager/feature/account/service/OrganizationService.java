package cz.artcollectionmanager.feature.account.service;

import cz.artcollectionmanager.feature.account.dto.MemberResponse;
import cz.artcollectionmanager.feature.account.exception.AlreadyMemberException;
import cz.artcollectionmanager.feature.account.exception.CannotRemoveSelfException;
import cz.artcollectionmanager.feature.account.exception.LastAdminException;
import cz.artcollectionmanager.feature.account.model.*;
import cz.artcollectionmanager.feature.account.repository.OrganizationMemberRepository;
import cz.artcollectionmanager.feature.account.repository.OrganizationRepository;
import cz.artcollectionmanager.common.email.EmailService;
import cz.artcollectionmanager.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final InvitationService invitationService;
    private final UserService userService;
    private final EmailService emailService;

    @Value("${app.verification.base-url}")
    private String baseUrl;

    // ── Queries ───────────────────────────────────────────────────────────────

    public Optional<OrganizationMember> findMemberByUserId(UUID userId) {
        return memberRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> getMembers(UUID organizationId) {
        return memberRepository.findAllByOrganizationId(organizationId).stream()
                .map(om -> new MemberResponse(
                        om.getUser().getId(),
                        om.getUser().getFirstName(),
                        om.getUser().getLastName(),
                        om.getUser().getEmail(),
                        om.getRole().name(),
                        om.getCreatedAt()
                ))
                .toList();
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    @Transactional
    public OrganizationMember createWithAdmin(String name, OrganizationType type, User admin) {
        Organization organization = Organization.builder()
                .name(name)
                .type(type)
                .build();
        organizationRepository.save(organization);

        OrganizationMember member = OrganizationMember.builder()
                .id(new OrganizationMemberId(admin.getId(), organization.getId()))
                .user(admin)
                .organization(organization)
                .role(Role.ADMIN)
                .build();
        return memberRepository.save(member);
    }

    @Transactional
    public void inviteOrAddMember(String email, UUID organizationId, Role role, UUID inviterUserId) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("ORGANIZATION_NOT_FOUND"));

        userService.findByEmail(email).ifPresentOrElse(
                existingUser -> addMember(existingUser, organization, role),
                () -> {
                    if (invitationService.pendingInvitationExists(email, organization)) {
                        throw new AlreadyMemberException();
                    }
                    User inviter = userService.findById(inviterUserId)
                            .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND"));
                    String token = invitationService.issue(email, organization, role);
                    String inviterName = inviter.getFirstName() + " " + inviter.getLastName();
                    emailService.sendInvitation(
                            email,
                            inviterName,
                            organization.getName(),
                            baseUrl + "/accept-invite?token=" + token
                    );
                }
        );
    }

    @Transactional
    public void addMember(User user, Organization organization, Role role) {
        if (memberRepository.existsByOrganizationIdAndUserId(organization.getId(), user.getId())) {
            throw new AlreadyMemberException();
        }
        OrganizationMember member = OrganizationMember.builder()
                .id(new OrganizationMemberId(user.getId(), organization.getId()))
                .user(user)
                .organization(organization)
                .role(role)
                .build();
        memberRepository.save(member);
    }

    @Transactional
    public void updateMemberRole(UUID organizationId, UUID userId, Role newRole) {
        OrganizationMember member = memberRepository.findById(new OrganizationMemberId(userId, organizationId))
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        if (member.getRole() == Role.ADMIN && newRole != Role.ADMIN) {
            long adminCount = memberRepository.countByOrganizationIdAndRole(organizationId, Role.ADMIN);
            if (adminCount <= 1) {
                throw new LastAdminException();
            }
        }
        member.setRole(newRole);
        memberRepository.save(member);
    }

    @Transactional
    public void removeMember(UUID organizationId, UUID userId, UUID requestingUserId) {
        if (userId.equals(requestingUserId)) {
            throw new CannotRemoveSelfException();
        }

        OrganizationMember member = memberRepository.findById(new OrganizationMemberId(userId, organizationId))
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        if (member.getRole() == Role.ADMIN) {
            long adminCount = memberRepository.countByOrganizationIdAndRole(organizationId, Role.ADMIN);
            if (adminCount <= 1) {
                throw new LastAdminException();
            }
        }
        memberRepository.delete(member);
    }
}
