package cz.artcollectionmanager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Smoke test for the integration test infrastructure.
 * Verifies that the PostgreSQL Testcontainer starts, Flyway migrations run,
 * and the pg_trgm + unaccent extensions are available.
 */
class InfrastructureSmokeIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    DataSource dataSource;

    @Test
    void containerIsRunning_withFlywayMigrationsApplied() throws Exception {
        try (Connection conn = dataSource.getConnection();
             ResultSet rs = conn.createStatement().executeQuery(
                     "SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getString("version")).isNotBlank();
        }
    }

    @Test
    void pgTrgmExtension_isInstalled() throws Exception {
        try (Connection conn = dataSource.getConnection();
             ResultSet rs = conn.createStatement().executeQuery(
                     "SELECT 'krajina'::text % 'kraj'::text AS matches")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getBoolean("matches")).isTrue();
        }
    }

    @Test
    void fUnaccentFunction_stripsCzechDiacritics() throws Exception {
        try (Connection conn = dataSource.getConnection();
             ResultSet rs = conn.createStatement().executeQuery(
                     "SELECT public.f_unaccent('Příhláška') AS unaccented")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getString("unaccented")).isEqualTo("Prihlaska");
        }
    }
}
