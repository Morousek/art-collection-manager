package cz.artcollectionmanager.feature.creator.repository;

import cz.artcollectionmanager.feature.creator.model.Creator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CreatorRepository extends JpaRepository<Creator, UUID> {

    Optional<Creator> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Page<Creator> findByOrganizationId(UUID organizationId, Pageable pageable);

    @Query(value = """
            SELECT c.* FROM creator c
            WHERE c.organization_id = :orgId
              AND (
                f_unaccent(lower(c.name)) % f_unaccent(lower(:query))
                OR f_unaccent(lower(c.name)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
              )
            ORDER BY similarity(f_unaccent(lower(c.name)), f_unaccent(lower(:query))) DESC
            LIMIT 5
            """, nativeQuery = true)
    List<Creator> suggest(@Param("orgId") UUID orgId, @Param("query") String query);

    @Query(
            value = """
                    SELECT c.* FROM creator c
                    WHERE c.organization_id = :orgId
                      AND (
                        :query IS NULL
                        OR f_unaccent(lower(c.name)) % f_unaccent(lower(:query))
                        OR f_unaccent(lower(c.name)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
                      )
                    ORDER BY
                      CASE WHEN :query IS NOT NULL
                           THEN similarity(f_unaccent(lower(c.name)), f_unaccent(lower(:query)))
                      END DESC NULLS LAST,
                      c.name ASC
                    """,
            countQuery = """
                    SELECT COUNT(c.id) FROM creator c
                    WHERE c.organization_id = :orgId
                      AND (
                        :query IS NULL
                        OR f_unaccent(lower(c.name)) % f_unaccent(lower(:query))
                        OR f_unaccent(lower(c.name)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
                      )
                    """,
            nativeQuery = true
    )
    Page<Creator> search(@Param("orgId") UUID orgId, @Param("query") String query, Pageable pageable);
}
