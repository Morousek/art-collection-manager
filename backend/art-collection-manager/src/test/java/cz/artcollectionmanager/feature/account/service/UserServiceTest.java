package cz.artcollectionmanager.feature.account.service;

import cz.artcollectionmanager.feature.account.model.User;
import cz.artcollectionmanager.feature.account.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserService service;

    @Nested
    @DisplayName("findById / findByEmail / existsByEmail")
    class Queries {

        @Test
        void findById_delegatesToRepo() {
            UUID id = UUID.randomUUID();
            when(userRepository.findById(id)).thenReturn(Optional.empty());
            assertThat(service.findById(id)).isEmpty();
            verify(userRepository).findById(id);
        }

        @Test
        void findByEmail_delegatesToRepo() {
            when(userRepository.findByEmail("u@example.com")).thenReturn(Optional.empty());
            assertThat(service.findByEmail("u@example.com")).isEmpty();
        }

        @Test
        void existsByEmail_delegatesToRepo() {
            when(userRepository.existsByEmail("u@example.com")).thenReturn(true);
            assertThat(service.existsByEmail("u@example.com")).isTrue();
        }
    }

    @Nested
    @DisplayName("verifyEmail")
    class VerifyEmail {

        @Test
        void setsFlagAndSaves() {
            User u = User.builder().id(UUID.randomUUID()).email("u@x").passwordHash("h")
                    .firstName("X").lastName("Y").emailVerified(false).build();

            service.verifyEmail(u);

            assertThat(u.isEmailVerified()).isTrue();
            verify(userRepository).save(u);
        }

        @Test
        void isIdempotent_whenAlreadyVerified() {
            User u = User.builder().id(UUID.randomUUID()).email("u@x").passwordHash("h")
                    .firstName("X").lastName("Y").emailVerified(true).build();

            service.verifyEmail(u);

            assertThat(u.isEmailVerified()).isTrue();
            verify(userRepository).save(u);  // Still saved, but state unchanged
        }
    }

    @Nested
    @DisplayName("updatePassword")
    class UpdatePassword {

        @Test
        void hashesPasswordViaEncoder_andSaves() {
            User u = User.builder().id(UUID.randomUUID()).email("u@x").passwordHash("old")
                    .firstName("X").lastName("Y").build();
            when(passwordEncoder.encode("newPlain")).thenReturn("newHashed");

            service.updatePassword(u, "newPlain");

            assertThat(u.getPasswordHash()).isEqualTo("newHashed");
            verify(userRepository).save(u);
        }
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void hashesPassword_andSavesUser() {
            when(passwordEncoder.encode("plain")).thenReturn("hashed");
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            when(userRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            User result = service.create("u@example.com", "plain", "John", "Doe");

            User saved = captor.getValue();
            assertThat(saved.getEmail()).isEqualTo("u@example.com");
            assertThat(saved.getPasswordHash()).isEqualTo("hashed");
            assertThat(saved.getFirstName()).isEqualTo("John");
            assertThat(saved.getLastName()).isEqualTo("Doe");
            assertThat(result).isEqualTo(saved);
        }

        @Test
        void doesNotStorePlaintext() {
            // Defensive check that we never persist the raw password
            when(passwordEncoder.encode(any())).thenReturn("$2a$bcrypt-hash");
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            when(userRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.create("u@example.com", "verysecret", "X", "Y");

            assertThat(captor.getValue().getPasswordHash()).doesNotContain("verysecret");
        }
    }
}
