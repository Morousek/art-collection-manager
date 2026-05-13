package cz.artcollectionmanager.feature.account.service;

import cz.artcollectionmanager.common.email.EmailService;
import cz.artcollectionmanager.common.exception.ResourceNotFoundException;
import cz.artcollectionmanager.feature.account.exception.AlreadyMemberException;
import cz.artcollectionmanager.feature.account.exception.CannotRemoveSelfException;
import cz.artcollectionmanager.feature.account.exception.LastAdminException;
import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.account.model.OrganizationMember;
import cz.artcollectionmanager.feature.account.model.OrganizationMemberId;
import cz.artcollectionmanager.feature.account.model.OrganizationType;
import cz.artcollectionmanager.feature.account.model.Role;
import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.account.repository.OrganizationMemberRepository;
import cz.artcollectionmanager.feature.account.repository.OrganizationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceTest {

    @Mock OrganizationRepository organizationRepository;
    @Mock OrganizationMemberRepository memberRepository;
    @Mock InvitationService invitationService;
    @Mock UserService userService;
    @Mock EmailService emailService;
    @InjectMocks OrganizationService service;

    static final String BASE_URL = "https://app.example.com";
    static final UUID ORG_ID = UUID.randomUUID();
    static final UUID INVITER_ID = UUID.randomUUID();

    @BeforeEach
    void setBaseUrl() {
        ReflectionTestUtils.setField(service, "baseUrl", BASE_URL);
    }

    private static User user(UUID id, String email) {
        return User.builder().id(id).email(email).passwordHash("h").firstName("X").lastName("Y").build();
    }

    private static Organization org() {
        return Organization.builder().id(ORG_ID).name("Galerie").type(OrganizationType.ORGANIZATION).build();
    }

    @Nested
    @DisplayName("createWithAdmin")
    class CreateWithAdmin {

        @Test
        void createsOrgAndMember_withAdminRole() {
            User admin = user(UUID.randomUUID(), "admin@example.com");
            ArgumentCaptor<Organization> orgCaptor = ArgumentCaptor.forClass(Organization.class);
            when(organizationRepository.save(orgCaptor.capture())).thenAnswer(inv -> {
                Organization o = inv.getArgument(0);
                o.setId(ORG_ID);
                return o;
            });
            ArgumentCaptor<OrganizationMember> memberCaptor = ArgumentCaptor.forClass(OrganizationMember.class);
            when(memberRepository.save(memberCaptor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.createWithAdmin("Galerie", OrganizationType.ORGANIZATION, admin);

            assertThat(orgCaptor.getValue().getName()).isEqualTo("Galerie");
            assertThat(memberCaptor.getValue().getRole()).isEqualTo(Role.ADMIN);
            assertThat(memberCaptor.getValue().getUser()).isEqualTo(admin);
        }
    }

    @Nested
    @DisplayName("inviteOrAddMember")
    class InviteOrAddMember {

        @Test
        void existingUser_addsAsMember_noEmailSent() {
            User existing = user(UUID.randomUUID(), "existing@example.com");
            when(organizationRepository.findById(ORG_ID)).thenReturn(Optional.of(org()));
            when(userService.findByEmail("existing@example.com")).thenReturn(Optional.of(existing));
            when(memberRepository.existsByOrganizationIdAndUserId(ORG_ID, existing.getId())).thenReturn(false);

            service.inviteOrAddMember("existing@example.com", ORG_ID, Role.EMPLOYEE, INVITER_ID);

            verify(memberRepository).save(any(OrganizationMember.class));
            verify(invitationService, never()).issue(any(), any(), any());
            verify(emailService, never()).sendInvitation(any(), any(), any(), any());
        }

        @Test
        void existingUserAlreadyMember_throwsAlreadyMember() {
            User existing = user(UUID.randomUUID(), "existing@example.com");
            when(organizationRepository.findById(ORG_ID)).thenReturn(Optional.of(org()));
            when(userService.findByEmail("existing@example.com")).thenReturn(Optional.of(existing));
            when(memberRepository.existsByOrganizationIdAndUserId(ORG_ID, existing.getId())).thenReturn(true);

            assertThatThrownBy(() -> service.inviteOrAddMember("existing@example.com", ORG_ID,
                    Role.EMPLOYEE, INVITER_ID))
                    .isInstanceOf(AlreadyMemberException.class);
        }

        @Test
        void newUser_noPending_issuesInvitation_andSendsEmail() {
            Organization o = org();
            User inviter = user(INVITER_ID, "inviter@example.com");
            inviter.setFirstName("Anna");
            inviter.setLastName("Nováková");
            when(organizationRepository.findById(ORG_ID)).thenReturn(Optional.of(o));
            when(userService.findByEmail("new@example.com")).thenReturn(Optional.empty());
            when(invitationService.pendingInvitationExists("new@example.com", o)).thenReturn(false);
            when(userService.findById(INVITER_ID)).thenReturn(Optional.of(inviter));
            when(invitationService.issue("new@example.com", o, Role.EMPLOYEE)).thenReturn("token");

            service.inviteOrAddMember("new@example.com", ORG_ID, Role.EMPLOYEE, INVITER_ID);

            verify(emailService).sendInvitation("new@example.com", "Anna Nováková", "Galerie",
                    BASE_URL + "/accept-invite?token=token");
        }

        @Test
        void newUser_pendingInvitationExists_throwsAlreadyMember() {
            Organization o = org();
            when(organizationRepository.findById(ORG_ID)).thenReturn(Optional.of(o));
            when(userService.findByEmail("new@example.com")).thenReturn(Optional.empty());
            when(invitationService.pendingInvitationExists("new@example.com", o)).thenReturn(true);

            assertThatThrownBy(() -> service.inviteOrAddMember("new@example.com", ORG_ID,
                    Role.EMPLOYEE, INVITER_ID))
                    .isInstanceOf(AlreadyMemberException.class);
            verify(invitationService, never()).issue(any(), any(), any());
        }

        @Test
        void throwsResourceNotFound_whenOrganizationMissing() {
            when(organizationRepository.findById(ORG_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.inviteOrAddMember("new@example.com", ORG_ID,
                    Role.EMPLOYEE, INVITER_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("addMember")
    class AddMember {

        @Test
        void persists_whenNotYetMember() {
            User u = user(UUID.randomUUID(), "u@example.com");
            Organization o = org();
            when(memberRepository.existsByOrganizationIdAndUserId(ORG_ID, u.getId())).thenReturn(false);

            service.addMember(u, o, Role.EMPLOYEE);

            verify(memberRepository).save(any(OrganizationMember.class));
        }

        @Test
        void throwsAlreadyMember_whenDuplicate() {
            User u = user(UUID.randomUUID(), "u@example.com");
            Organization o = org();
            when(memberRepository.existsByOrganizationIdAndUserId(ORG_ID, u.getId())).thenReturn(true);

            assertThatThrownBy(() -> service.addMember(u, o, Role.EMPLOYEE))
                    .isInstanceOf(AlreadyMemberException.class);
            verify(memberRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("updateMemberRole")
    class UpdateMemberRole {

        @Test
        void demotingLastAdmin_throwsLastAdmin() {
            UUID userId = UUID.randomUUID();
            OrganizationMember m = OrganizationMember.builder()
                    .id(new OrganizationMemberId(userId, ORG_ID))
                    .role(Role.ADMIN).build();
            when(memberRepository.findById(new OrganizationMemberId(userId, ORG_ID))).thenReturn(Optional.of(m));
            when(memberRepository.countByOrganizationIdAndRole(ORG_ID, Role.ADMIN)).thenReturn(1L);

            assertThatThrownBy(() -> service.updateMemberRole(ORG_ID, userId, Role.EMPLOYEE))
                    .isInstanceOf(LastAdminException.class);
            verify(memberRepository, never()).save(any());
        }

        @Test
        void demotingAdmin_succeeds_whenOtherAdminsExist() {
            UUID userId = UUID.randomUUID();
            OrganizationMember m = OrganizationMember.builder()
                    .id(new OrganizationMemberId(userId, ORG_ID))
                    .role(Role.ADMIN).build();
            when(memberRepository.findById(new OrganizationMemberId(userId, ORG_ID))).thenReturn(Optional.of(m));
            when(memberRepository.countByOrganizationIdAndRole(ORG_ID, Role.ADMIN)).thenReturn(2L);

            service.updateMemberRole(ORG_ID, userId, Role.EMPLOYEE);

            assertThat(m.getRole()).isEqualTo(Role.EMPLOYEE);
            verify(memberRepository).save(m);
        }

        @Test
        void promotingEmployee_doesNotCheckAdminCount() {
            UUID userId = UUID.randomUUID();
            OrganizationMember m = OrganizationMember.builder()
                    .id(new OrganizationMemberId(userId, ORG_ID))
                    .role(Role.EMPLOYEE).build();
            when(memberRepository.findById(new OrganizationMemberId(userId, ORG_ID))).thenReturn(Optional.of(m));

            service.updateMemberRole(ORG_ID, userId, Role.ADMIN);

            verify(memberRepository, never()).countByOrganizationIdAndRole(any(), any());
            assertThat(m.getRole()).isEqualTo(Role.ADMIN);
        }

        @Test
        void throwsResourceNotFound_whenMemberMissing() {
            UUID userId = UUID.randomUUID();
            when(memberRepository.findById(new OrganizationMemberId(userId, ORG_ID))).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.updateMemberRole(ORG_ID, userId, Role.ADMIN))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("removeMember")
    class RemoveMember {

        @Test
        void selfRemoval_throwsCannotRemoveSelf() {
            UUID id = UUID.randomUUID();

            assertThatThrownBy(() -> service.removeMember(ORG_ID, id, id))
                    .isInstanceOf(CannotRemoveSelfException.class);
            verify(memberRepository, never()).delete(any());
        }

        @Test
        void removingLastAdmin_throwsLastAdmin() {
            UUID userId = UUID.randomUUID();
            UUID requesterId = UUID.randomUUID();
            OrganizationMember m = OrganizationMember.builder()
                    .id(new OrganizationMemberId(userId, ORG_ID))
                    .role(Role.ADMIN).build();
            when(memberRepository.findById(new OrganizationMemberId(userId, ORG_ID))).thenReturn(Optional.of(m));
            when(memberRepository.countByOrganizationIdAndRole(ORG_ID, Role.ADMIN)).thenReturn(1L);

            assertThatThrownBy(() -> service.removeMember(ORG_ID, userId, requesterId))
                    .isInstanceOf(LastAdminException.class);
            verify(memberRepository, never()).delete(any());
        }

        @Test
        void removingEmployee_succeedsWithoutAdminCheck() {
            UUID userId = UUID.randomUUID();
            UUID requesterId = UUID.randomUUID();
            OrganizationMember m = OrganizationMember.builder()
                    .id(new OrganizationMemberId(userId, ORG_ID))
                    .role(Role.EMPLOYEE).build();
            when(memberRepository.findById(new OrganizationMemberId(userId, ORG_ID))).thenReturn(Optional.of(m));

            service.removeMember(ORG_ID, userId, requesterId);

            verify(memberRepository, never()).countByOrganizationIdAndRole(any(), any());
            verify(memberRepository).delete(m);
        }

        @Test
        void removingAdmin_succeeds_whenOtherAdminsExist() {
            UUID userId = UUID.randomUUID();
            UUID requesterId = UUID.randomUUID();
            OrganizationMember m = OrganizationMember.builder()
                    .id(new OrganizationMemberId(userId, ORG_ID))
                    .role(Role.ADMIN).build();
            when(memberRepository.findById(new OrganizationMemberId(userId, ORG_ID))).thenReturn(Optional.of(m));
            when(memberRepository.countByOrganizationIdAndRole(ORG_ID, Role.ADMIN)).thenReturn(3L);

            service.removeMember(ORG_ID, userId, requesterId);

            verify(memberRepository).delete(m);
        }
    }
}
