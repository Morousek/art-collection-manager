package cz.artcollectionmanager.feature.account.repository;

import cz.artcollectionmanager.feature.account.model.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {
}
