package cz.artcollectionmanager.feature.account.repository;

import cz.artcollectionmanager.feature.account.model.OrganizationMember;
import cz.artcollectionmanager.feature.account.model.OrganizationMemberId;
import cz.artcollectionmanager.feature.account.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationMemberRepository extends JpaRepository<OrganizationMember, OrganizationMemberId> {

    @Query("SELECT om FROM OrganizationMember om JOIN FETCH om.organization WHERE om.user.id = :userId")
    Optional<OrganizationMember> findByUserId(@Param("userId") UUID userId);

    @Query("SELECT om FROM OrganizationMember om JOIN FETCH om.user WHERE om.id.organizationId = :organizationId")
    List<OrganizationMember> findAllByOrganizationId(@Param("organizationId") UUID organizationId);

    @Query("SELECT COUNT(om) > 0 FROM OrganizationMember om WHERE om.id.organizationId = :organizationId AND om.id.userId = :userId")
    boolean existsByOrganizationIdAndUserId(@Param("organizationId") UUID organizationId, @Param("userId") UUID userId);

    @Query("SELECT COUNT(om) FROM OrganizationMember om WHERE om.id.organizationId = :organizationId AND om.role = :role")
    long countByOrganizationIdAndRole(@Param("organizationId") UUID organizationId, @Param("role") Role role);
}
