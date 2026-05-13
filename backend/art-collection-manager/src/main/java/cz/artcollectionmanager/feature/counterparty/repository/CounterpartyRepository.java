package cz.artcollectionmanager.feature.counterparty.repository;

import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CounterpartyRepository extends JpaRepository<Counterparty, UUID> {

    Optional<Counterparty> findByIdAndOrganizationId(UUID id, UUID organizationId);

    @Query(value = """
            SELECT c.* FROM counterparty c
            WHERE c.organization_id = :orgId
              AND (
                f_unaccent(lower(c.name)) % f_unaccent(lower(:query))
                OR f_unaccent(lower(c.name)) ILIKE '%' || f_unaccent(lower(:query)) || '%'
              )
            ORDER BY similarity(f_unaccent(lower(c.name)), f_unaccent(lower(:query))) DESC
            LIMIT 5
            """, nativeQuery = true)
    List<Counterparty> suggest(@Param("orgId") UUID orgId, @Param("query") String query);
}
