package cz.artcollectionmanager;

import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for repository integration tests.
 *
 * The PostgreSQL 17 container is started once via a static initializer and shared across all
 * test classes for the entire JVM lifetime — Testcontainers stops it on JVM shutdown via Ryuk.
 *
 * Why no {@code @Testcontainers + @Container}: those annotations stop and restart the container
 * between test classes, assigning a new random port each time. Spring's context cache holds onto
 * the original JDBC URL, leading to "connection refused" errors on the second test class.
 *
 * Usage: extend this class and inject the repository under test via {@code @Autowired}.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    protected static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:17-alpine");

    static {
        postgres.start();
    }
}
