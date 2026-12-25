package org.bonhomie.repo;

import java.util.List;
import java.util.UUID;
import org.bonhomie.domain.EmergencyContact;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmergencyContactRepository extends JpaRepository<EmergencyContact, UUID> {

    List<EmergencyContact> findByJurisdictionStartingWithAndCategory(String jurisdictionPrefix, String category);

    List<EmergencyContact> findByJurisdictionStartingWith(String jurisdictionPrefix);
}
