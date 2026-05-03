package cz.artcollectionmanager.feature.auth.service;

import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.auth.exception.VerificationTokenExpiredException;
import cz.artcollectionmanager.feature.auth.exception.VerificationTokenUsedException;
import cz.artcollectionmanager.feature.auth.model.VerificationToken;
import cz.artcollectionmanager.feature.auth.model.VerificationTokenType;
import cz.artcollectionmanager.feature.auth.repository.VerificationTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VerificationTokenServiceTest {

    @Mock VerificationTokenRepository repository;

    VerificationTokenService service;

    static final long EMAIL_HOURS = 24L;
    static final long RESET_HOURS = 1L;

    @BeforeEach
    void setUp() {
        service = new VerificationTokenService(repository, EMAIL_HOURS, RESET_HOURS);
    }

    private static User user() {
        return User.builder().id(UUID.randomUUID()).email("u@example.com")
                .passwordHash("h").firstName("X").lastName("Y").build();
    }

    private static VerificationToken token(User u, VerificationTokenType type, boolean used, Instant expiresAt) {
        return VerificationToken.builder()
                .id(UUID.randomUUID()).user(u).tokenHash("h").type(type).used(used).expiresAt(expiresAt).build();
    }

    @Nested
    @DisplayName("issue")
    class Issue {

        @Test
        void deletesPreviousUnusedTokens_thenSaves_andReturnsRaw() {
            User u = user();
            ArgumentCaptor<VerificationToken> captor = ArgumentCaptor.forClass(VerificationToken.class);
            when(repository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            String raw = service.issue(u, VerificationTokenType.EMAIL_VERIFICATION);

            assertThat(raw).isNotBlank();
            verify(repository).deleteAllUnusedByUserIdAndType(u.getId(), VerificationTokenType.EMAIL_VERIFICATION);
            VerificationToken saved = captor.getValue();
            assertThat(saved.getUser()).isEqualTo(u);
            assertThat(saved.getType()).isEqualTo(VerificationTokenType.EMAIL_VERIFICATION);
            assertThat(saved.getTokenHash()).isNotEqualTo(raw);
        }

        @Test
        void usesEmailVerificationExpiration_forEmailType() {
            ArgumentCaptor<VerificationToken> captor = ArgumentCaptor.forClass(VerificationToken.class);
            when(repository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.issue(user(), VerificationTokenType.EMAIL_VERIFICATION);

            Instant expiresAt = captor.getValue().getExpiresAt();
            long hours = ChronoUnit.HOURS.between(Instant.now(), expiresAt);
            // Should be ~24h (allowing small clock drift)
            assertThat(hours).isBetween(EMAIL_HOURS - 1, EMAIL_HOURS);
        }

        @Test
        void usesPasswordResetExpiration_forPasswordResetType() {
            ArgumentCaptor<VerificationToken> captor = ArgumentCaptor.forClass(VerificationToken.class);
            when(repository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.issue(user(), VerificationTokenType.PASSWORD_RESET);

            Instant expiresAt = captor.getValue().getExpiresAt();
            long minutes = ChronoUnit.MINUTES.between(Instant.now(), expiresAt);
            assertThat(minutes).isBetween(RESET_HOURS * 60 - 1, RESET_HOURS * 60);
        }
    }

    @Nested
    @DisplayName("validate")
    class Validate {

        @Test
        void throwsExpired_whenTokenNotFound() {
            when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.validate("anything", VerificationTokenType.EMAIL_VERIFICATION))
                    .isInstanceOf(VerificationTokenExpiredException.class);
        }

        @Test
        void throwsExpired_whenTokenPurposeDoesNotMatch() {
            // Tokens issued for a different purpose are rejected.
            VerificationToken t = token(user(), VerificationTokenType.PASSWORD_RESET, false,
                    Instant.now().plusSeconds(3600));
            when(repository.findByTokenHash(any())).thenReturn(Optional.of(t));

            assertThatThrownBy(() -> service.validate("anything", VerificationTokenType.EMAIL_VERIFICATION))
                    .isInstanceOf(VerificationTokenExpiredException.class);
        }

        @Test
        void throwsUsed_whenAlreadyConsumed() {
            VerificationToken t = token(user(), VerificationTokenType.EMAIL_VERIFICATION, true,
                    Instant.now().plusSeconds(3600));
            when(repository.findByTokenHash(any())).thenReturn(Optional.of(t));

            assertThatThrownBy(() -> service.validate("anything", VerificationTokenType.EMAIL_VERIFICATION))
                    .isInstanceOf(VerificationTokenUsedException.class);
        }

        @Test
        void throwsExpired_whenPastExpiration() {
            VerificationToken t = token(user(), VerificationTokenType.EMAIL_VERIFICATION, false,
                    Instant.now().minusSeconds(1));
            when(repository.findByTokenHash(any())).thenReturn(Optional.of(t));

            assertThatThrownBy(() -> service.validate("anything", VerificationTokenType.EMAIL_VERIFICATION))
                    .isInstanceOf(VerificationTokenExpiredException.class);
        }

        @Test
        void returnsToken_withoutMarkingUsed() {
            VerificationToken t = token(user(), VerificationTokenType.EMAIL_VERIFICATION, false,
                    Instant.now().plusSeconds(3600));
            when(repository.findByTokenHash(any())).thenReturn(Optional.of(t));

            VerificationToken result = service.validate("anything", VerificationTokenType.EMAIL_VERIFICATION);

            assertThat(result).isEqualTo(t);
            assertThat(t.isUsed()).isFalse();  // validate does NOT consume; caller must call consume()
        }
    }

    @Nested
    @DisplayName("consume")
    class Consume {

        @Test
        void marksAsUsedAndSaves() {
            VerificationToken t = token(user(), VerificationTokenType.EMAIL_VERIFICATION, false,
                    Instant.now().plusSeconds(3600));

            service.consume(t);

            assertThat(t.isUsed()).isTrue();
            verify(repository).save(t);
        }
    }

    @Nested
    @DisplayName("cleanupExpiredAndUsed")
    class Cleanup {

        @Test
        void delegatesToRepo() {
            service.cleanupExpiredAndUsed();
            verify(repository).deleteAllExpiredOrUsed(any());
        }
    }
}
