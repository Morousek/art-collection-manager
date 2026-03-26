package cz.artcollectionmanager.feature.group.repository;

import cz.artcollectionmanager.feature.group.model.Group;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GroupRepository extends JpaRepository<Group, UUID> {

    Page<Group> findByOrganizationId(UUID organizationId, Pageable pageable);

    Optional<Group> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
