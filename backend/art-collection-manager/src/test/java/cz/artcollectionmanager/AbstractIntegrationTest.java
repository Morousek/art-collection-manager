package cz.artcollectionmanager;

import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for repository integration tests.
 *
 * Locally, the PostgreSQL 17 container is started once and shared across all test classes.
 * In CI, the GitLab PostgreSQL service is used via SPRING_DATASOURCE_* variables instead,
 * so the runner does not need Docker access for Testcontainers.
 *
 * Usage: extend this class and inject the repository under test via {@code @Autowired}.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    protected static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:17-alpine");

    @DynamicPropertySource
    static void registerDataSourceProperties(DynamicPropertyRegistry registry) {
        if (isCi()) {
            requireCiDataSource();
            return;
        }

        postgres.start();
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    private static boolean isCi() {
        return "true".equalsIgnoreCase(System.getenv("CI"));
    }

    private static void requireCiDataSource() {
        if (System.getenv("SPRING_DATASOURCE_URL") == null
                && System.getProperty("spring.datasource.url") == null) {
            throw new IllegalStateException(
                    "CI integration tests require SPRING_DATASOURCE_URL or spring.datasource.url"
            );
        }
    }
}
