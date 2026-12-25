package org.bonhomie.api;

import java.util.List;
import org.bonhomie.domain.EmergencyContact;
import org.bonhomie.repo.EmergencyContactRepository;
import org.springframework.web.bind.annotation.*;

/**
 * Crisis escalation.
 *
 * <p>This path never goes through retrieval or a model. Suicide risk, domestic
 * violence, child endangerment and medical emergencies are handed straight to
 * the correct local service.
 *
 * <p>Placeholder rows are filtered out, because returning a half-filled record
 * to someone in crisis is worse than returning nothing. Lookup narrows a
 * regional code to its country first, since emergency numbers are national.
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

    private String countryOf(String jurisdiction) {
        int dash = jurisdiction.indexOf('-');
        return dash > 0 ? jurisdiction.substring(0, dash) : jurisdiction;
    }
}
