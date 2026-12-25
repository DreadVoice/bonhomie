package org.bonhomie.api;

import java.util.List;
import org.bonhomie.domain.EmergencyContact;
import org.bonhomie.repo.EmergencyContactRepository;
import org.springframework.web.bind.annotation.*;

/**
 * Crisis escalation. This path must never go through retrieval or a model:
 * suicide risk, domestic violence, child endangerment and medical emergencies
 * are handed straight to the correct local service.
 *
 * <p>Placeholder rows are filtered out. Returning a half-filled record to
 * someone in crisis is worse than returning nothing.
 */
@RestController
@RequestMapping("/api/v1/emergency")
public class EmergencyController {

    private final EmergencyContactRepository repository;

    public EmergencyController(EmergencyContactRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<EmergencyContact> contacts(
            @RequestParam String jurisdiction,
            @RequestParam(required = false) String category) {

        List<EmergencyContact> found = (category == null || category.isBlank())
                ? repository.findByJurisdictionStartingWith(countryOf(jurisdiction))
                : repository.findByJurisdictionStartingWithAndCategory(countryOf(jurisdiction), category);

        return found.stream().filter(EmergencyContact::isUsable).toList();
    }

    /** Emergency numbers are national, so narrow GB-SHR to GB before lookup. */
    private String countryOf(String jurisdiction) {
        int dash = jurisdiction.indexOf('-');
        return dash > 0 ? jurisdiction.substring(0, dash) : jurisdiction;
    }
}
