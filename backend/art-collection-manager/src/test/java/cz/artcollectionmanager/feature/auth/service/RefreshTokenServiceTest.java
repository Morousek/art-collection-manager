package cz.artcollectionmanager.feature.auth.service;

import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.auth.exception.InvalidRefreshTokenException;
import cz.artcollectionmanager.feature.auth.model.RefreshToken;
import cz.artcollectionmanager.feature.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock RefreshTokenRepository repository;

    RefreshTokenService service;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenService(repository, 30L);
    }

    private static User user() {
        return User.builder().id(UUID.randomUUID()).email("u@example.com")
                .passwordHash("h").firstName("X").lastName("Y").emailVerified(true).build();
    }

    @Nested
    @DisplayName("issue")
    class Issue {

        @Test
        void persistsTokenWithHashAndExpiration_returnsRawToken() {
            User u = user();
            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            when(repository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            String raw = service.issue(u);

            RefreshToken saved = captor.getValue();
            assertThat(raw).isNotBlank();
            assertThat(saved.getUser()).isEqualTo(u);
            assertThat(saved.getTokenHash()).isNotEqualTo(raw);
            assertThat(saved.isRevoked()).isFalse();
            assertThat(saved.getExpiresAt()).isAfter(Instant.now());
            assertThat(saved.getExpiresAt()).isBefore(Instant.now().plusSeconds(31L * 24 * 3600));
        }

        @Test
        void differentRawTokens_haveDifferentHashes() {
            // Each issue() generates a fresh random token (collision check).
            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            when(repository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            String raw1 = service.issue(user());
            String raw2 = service.issue(user());

            assertThat(raw1).isNotEqualTo(raw2);
            assertThat(captor.getAllValues().get(0).getTokenHash())
                    .isNotEqualTo(captor.getAllValues().get(1).getTokenHash());
        }
    }

    @Nested
    @DisplayName("validateAndRotate")
    class ValidateAndRotate {

        @Test
        void throwsInvalid_whenTokenNotFound() {
            when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.validateAndRotate("anything"))
                    .isInstanceOf(InvalidRefreshTokenException.class);
        }

        @Test
        void throwsInvalid_whenRevoked() {
            RefreshToken token = RefreshToken.builder()
                    .id(UUID.randomUUID()).user(user()).tokenHash("h")
                    .expiresAt(Instant.now().plusSeconds(3600)).revoked(true).build();
            when(repository.findByTokenHash(any())).thenReturn(Optional.of(token));

            assertThatThrownBy(() -> service.validateAndRotate("anything"))
                    .isInstanceOf(InvalidRefreshTokenException.class);
            verify(repository, never()).save(any());
        }

        @Test
        void throwsInvalid_whenExpired() {
            RefreshToken token = RefreshToken.builder()
                    .id(UUID.randomUUID()).user(user()).tokenHash("h")
                    .expiresAt(Instant.now().minusSeconds(1)).revoked(false).build();
            when(repository.findByTokenHash(any())).thenReturn(Optional.of(token));

            assertThatThrownBy(() -> service.validateAndRotate("anything"))
                    .isInstanceOf(InvalidRefreshTokenException.class);
        }

        @Test
        void marksTokenRevoked_andReturnsUser() {
            User u = user();
            RefreshToken token = RefreshToken.builder()
                    .id(UUID.randomUUID()).user(u).tokenHash("h")
                    .expiresAt(Instant.now().plusSeconds(3600)).revoked(false).build();
            when(repository.findByTokenHash(any())).thenReturn(Optional.of(token));

            User result = service.validateAndRotate("anything");

            assertThat(result).isEqualTo(u);
            assertThat(token.isRevoked()).isTrue();
            verify(repository).save(token);
        }
    }

    @Nested
    @DisplayName("revoke")
    class Revoke {

        @Test
        void silentNoOp_whenTokenNotFound() {
            when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

            service.revoke("anything");

            verify(repository, never()).save(any());
        }

        @Test
        void marksAsRevoked_whenFound() {
            RefreshToken token = RefreshToken.builder()
                    .id(UUID.randomUUID()).user(user()).tokenHash("h")
                    .expiresAt(Instant.now().plusSeconds(3600)).revoked(false).build();
            when(repository.findByTokenHash(any())).thenReturn(Optional.of(token));

            service.revoke("anything");

            assertThat(token.isRevoked()).isTrue();
            verify(repository).save(token);
        }
    }

    @Nested
    @DisplayName("revokeAllByUser")
    class RevokeAllByUser {

        @Test
        void delegatesToRepo() {
            UUID userId = UUID.randomUUID();
            service.revokeAllByUser(userId);
            verify(repository).revokeAllByUserId(userId);
        }
    }

    @Nested
    @DisplayName("cleanupExpiredAndRevoked")
    class Cleanup {

        @Test
        void delegatesToRepo() {
            service.cleanupExpiredAndRevoked();
            verify(repository).deleteAllExpiredOrRevoked(any());
        }
    }
}
