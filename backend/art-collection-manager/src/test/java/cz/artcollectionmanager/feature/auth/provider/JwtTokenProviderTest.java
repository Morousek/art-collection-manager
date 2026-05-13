package cz.artcollectionmanager.feature.auth.provider;

import cz.artcollectionmanager.feature.account.model.Organization;
import cz.artcollectionmanager.feature.account.model.OrganizationMember;
import cz.artcollectionmanager.feature.account.model.OrganizationMemberId;
import cz.artcollectionmanager.feature.account.model.OrganizationType;
import cz.artcollectionmanager.feature.account.model.Role;
import cz.artcollectionmanager.feature.account.model.User;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    // 32 bytes minimum for HMAC-SHA256
    static final String SECRET = "super-secret-test-key-must-be-long-enough-for-hmac-256";
    static final long EXPIRATION_MS = 60_000L;  // 1 minute

    JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider(SECRET, EXPIRATION_MS);
    }

    private static User user(UUID id) {
        return User.builder().id(id).email("u@example.com").passwordHash("h")
                .firstName("X").lastName("Y").emailVerified(true).build();
    }

    private static OrganizationMember member(User user, UUID orgId, Role role) {
        Organization org = Organization.builder()
                .id(orgId).name("Org").type(OrganizationType.ORGANIZATION).build();
        return OrganizationMember.builder()
                .id(new OrganizationMemberId(user.getId(), orgId))
                .user(user).organization(org).role(role).build();
    }

    @Nested
    @DisplayName("generate")
    class Generate {

        @Test
        void producesValidJwt_thatCanBeRoundTripped() {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            User u = user(userId);
            OrganizationMember m = member(u, orgId, Role.ADMIN);

            String token = provider.generate(u, m);

            assertThat(token).isNotBlank();
            assertThat(token.split("\\.")).hasSize(3);  // header.payload.signature
            assertThat(provider.isValid(token)).isTrue();
        }
    }

    @Nested
    @DisplayName("isValid")
    class IsValid {

        @Test
        void returnsTrue_forFreshlyGeneratedToken() {
            User u = user(UUID.randomUUID());
            OrganizationMember m = member(u, UUID.randomUUID(), Role.EMPLOYEE);

            assertThat(provider.isValid(provider.generate(u, m))).isTrue();
        }

        @Test
        void returnsFalse_forNullToken() {
            assertThat(provider.isValid(null)).isFalse();
        }

        @Test
        void returnsFalse_forEmptyToken() {
            assertThat(provider.isValid("")).isFalse();
        }

        @Test
        void returnsFalse_forMalformedToken() {
            assertThat(provider.isValid("not-a-jwt")).isFalse();
            assertThat(provider.isValid("a.b.c")).isFalse();
        }

        @Test
        void returnsFalse_forTokenSignedByDifferentSecret() {
            JwtTokenProvider other = new JwtTokenProvider(
                    "different-secret-also-32-bytes-or-longer-for-hmac256", EXPIRATION_MS);
            User u = user(UUID.randomUUID());
            String otherToken = other.generate(u, member(u, UUID.randomUUID(), Role.ADMIN));

            assertThat(provider.isValid(otherToken)).isFalse();
        }

        @Test
        void returnsFalse_forExpiredToken() {
            JwtTokenProvider alreadyExpired = new JwtTokenProvider(SECRET, -1_000L);
            User u = user(UUID.randomUUID());
            String token = alreadyExpired.generate(u, member(u, UUID.randomUUID(), Role.ADMIN));

            assertThat(alreadyExpired.isValid(token)).isFalse();
        }
    }

    @Nested
    @DisplayName("extractClaims")
    class ExtractClaims {

        @Test
        void returnsClaimsWithUserIdOrgIdAndRole() {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            User u = user(userId);
            OrganizationMember m = member(u, orgId, Role.ADMIN);
            String token = provider.generate(u, m);

            AccessTokenClaims claims = provider.extractClaims(token);

            assertThat(claims.userId()).isEqualTo(userId);
            assertThat(claims.organizationId()).isEqualTo(orgId);
            assertThat(claims.role()).isEqualTo("ADMIN");
        }

        @Test
        void mapsEmployeeRole_asString() {
            User u = user(UUID.randomUUID());
            String token = provider.generate(u, member(u, UUID.randomUUID(), Role.EMPLOYEE));

            assertThat(provider.extractClaims(token).role()).isEqualTo("EMPLOYEE");
        }

        @Test
        void throwsException_forInvalidToken() {
            // Unlike isValid which swallows errors, extractClaims propagates them
            assertThatThrownBy(() -> provider.extractClaims("not-a-jwt"))
                    .isInstanceOf(JwtException.class);
        }
    }
}
