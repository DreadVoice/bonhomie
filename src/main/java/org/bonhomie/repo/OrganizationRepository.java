package org.bonhomie.repo;

import java.util.Optional;
import java.util.UUID;
import org.bonhomie.domain.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

    Optional<Organization> findBySourceSystemAndExternalId(String sourceSystem, String externalId);
}
