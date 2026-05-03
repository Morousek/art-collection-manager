package cz.artcollectionmanager.feature.account.service;

import cz.artcollectionmanager.feature.account.exception.InvitationExpiredException;
import cz.artcollectionmanager.feature.account.exception.InvitationNotFoundException;
import cz.artcollectionmanager.feature.account.model.Invitation;
import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.account.model.OrganizationType;
import cz.artcollectionmanager.feature.account.model.Role;
import cz.artcollectionmanager.feature.account.repository.InvitationRepository;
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

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvitationServiceTest {

    @Mock InvitationRepository invitationRepository;
    @InjectMocks InvitationService service;

    static final UUID ORG_ID = UUID.randomUUID();

    @BeforeEach
    void setExpiration() {
        ReflectionTestUtils.setField(service, "invitationExpirationHours", 48L);
    }

    private static Organization org() {
        return Organization.builder().id(ORG_ID).name("Galerie").type(OrganizationType.ORGANIZATION).build();
    }

    private static Invitation invitation(boolean used, Instant expiresAt) {
        return Invitation.builder()
                .id(UUID.randomUUID()).email("u@example.com").organization(org())
                .role(Role.EMPLOYEE).tokenHash("h").used(used).expiresAt(expiresAt).build();
    }

    @Nested
    @DisplayName("issue")
    class Issue {

        @Test
        void persistsInvitation_withTokenHashAndExpiration() {
            ArgumentCaptor<Invitation> captor = ArgumentCaptor.forClass(Invitation.class);
            when(invitationRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            String raw = service.issue("invited@example.com", org(), Role.ADMIN);

            Invitation saved = captor.getValue();
            assertThat(raw).isNotBlank();
            assertThat(saved.getEmail()).isEqualTo("invited@example.com");
            assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
            assertThat(saved.getTokenHash()).isNotEqualTo(raw);
            assertThat(saved.getExpiresAt()).isAfter(Instant.now());
        }
    }

    @Nested
    @DisplayName("validate")
    class Validate {

        @Test
        void throwsNotFound_whenTokenMissing() {
            when(invitationRepository.findByTokenHash(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.validate("anything"))
                    .isInstanceOf(InvitationNotFoundException.class);
        }

        @Test
        void throwsExpired_whenAlreadyUsed() {
            Invitation inv = invitation(true, Instant.now().plusSeconds(3600));
            when(invitationRepository.findByTokenHash(any())).thenReturn(Optional.of(inv));

            assertThatThrownBy(() -> service.validate("anything"))
                    .isInstanceOf(InvitationExpiredException.class);
        }

        @Test
        void throwsExpired_whenPastExpiration() {
            Invitation inv = invitation(false, Instant.now().minusSeconds(1));
            when(invitationRepository.findByTokenHash(any())).thenReturn(Optional.of(inv));

            assertThatThrownBy(() -> service.validate("anything"))
                    .isInstanceOf(InvitationExpiredException.class);
        }

        @Test
        void returnsInvitation_withoutMarkingUsed() {
            Invitation inv = invitation(false, Instant.now().plusSeconds(3600));
            when(invitationRepository.findByTokenHash(any())).thenReturn(Optional.of(inv));

            Invitation result = service.validate("anything");

            assertThat(result).isEqualTo(inv);
            assertThat(inv.isUsed()).isFalse();
        }
    }

    @Nested
    @DisplayName("consume")
    class Consume {

        @Test
        void marksUsedAndSaves() {
            Invitation inv = invitation(false, Instant.now().plusSeconds(3600));

            service.consume(inv);

            assertThat(inv.isUsed()).isTrue();
            verify(invitationRepository).save(inv);
        }
    }

    @Nested
    @DisplayName("pendingInvitationExists")
    class PendingExists {

        @Test
        void checksOnlyUnusedAndNotExpiredInvitations() {
            Organization o = org();
            when(invitationRepository.existsByEmailAndOrganizationIdAndUsedFalseAndExpiresAtAfter(
                    eq("u@example.com"), eq(ORG_ID), any())).thenReturn(true);

            assertThat(service.pendingInvitationExists("u@example.com", o)).isTrue();
        }
    }

    @Nested
    @DisplayName("cancel")
    class Cancel {

        @Test
        void deletesInvitation_whenOrganizationMatches() {
            UUID id = UUID.randomUUID();
            Invitation inv = Invitation.builder().id(id).email("u@x").organization(org())
                    .role(Role.EMPLOYEE).tokenHash("h").expiresAt(Instant.now().plusSeconds(3600)).build();
            when(invitationRepository.findById(id)).thenReturn(Optional.of(inv));

            service.cancel(id, ORG_ID);

            verify(invitationRepository).delete(inv);
        }

        @Test
        void throwsNotFound_whenOrganizationMismatch() {
            // Cross-org cancellation must be blocked
            UUID id = UUID.randomUUID();
            Invitation inv = Invitation.builder().id(id).email("u@x").organization(org())
                    .role(Role.EMPLOYEE).tokenHash("h").expiresAt(Instant.now().plusSeconds(3600)).build();
            when(invitationRepository.findById(id)).thenReturn(Optional.of(inv));

            assertThatThrownBy(() -> service.cancel(id, UUID.randomUUID()))
                    .isInstanceOf(InvitationNotFoundException.class);
            verify(invitationRepository, never()).delete(any());
        }

        @Test
        void throwsNotFound_whenInvitationMissing() {
            UUID id = UUID.randomUUID();
            when(invitationRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.cancel(id, ORG_ID))
                    .isInstanceOf(InvitationNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("cleanupExpiredAndUsed")
    class Cleanup {

        @Test
        void delegatesToRepo() {
            service.cleanupExpiredAndUsed();
            verify(invitationRepository).deleteAllExpiredOrUsed(any());
        }
    }
}
