package org.bonhomie.repo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bonhomie.domain.Location;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationRepository extends JpaRepository<Location, UUID> {
    List<Location> findByJurisdictionStartingWith(String jurisdictionPrefix);

    Optional<Location> findBySourceSystemAndExternalId(String sourceSystem, String externalId);
}
