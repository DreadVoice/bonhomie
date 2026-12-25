package org.bonhomie.api;

import jakarta.validation.constraints.NotBlank;
import org.bonhomie.BonhomieProperties;
import org.bonhomie.domain.TimeHorizon;
import org.bonhomie.search.ServiceSearchQuery;
import org.bonhomie.search.TriageService;
import org.bonhomie.search.TriagedResults;
import org.springframework.web.bind.annotation.*;

/**
 * Structured search over the service index.
 *
 * <p>The natural-language entry point sits in front of this endpoint rather
 * than replacing it: free text or a voice note in any language is routed
 * through the triage model to produce a {@link ServiceSearchQuery}, which this
 * endpoint then answers deterministically. Keeping the two separate means the
 * index stays queryable by partners and by the open API even when no model is
 * in the loop.
 */
@RestController
@RequestMapping("/api/v1")
public class SearchController {

    private final TriageService triageService;
    private final BonhomieProperties properties;

    public SearchController(TriageService triageService, BonhomieProperties properties) {
        this.triageService = triageService;
        this.properties = properties;
    }

    @PostMapping("/search")
    public TriagedResults search(@RequestBody SearchRequest request) {
        ServiceSearchQuery query = new ServiceSearchQuery(
                request.text(),
                request.jurisdiction(),
                request.latitude(),
                request.longitude(),
                request.radiusMetres(),
                request.horizon(),
                request.language(),
                request.limit() != null
                        ? Math.min(request.limit(), properties.search().maxResults())
                        : properties.search().maxResults());

        return triageService.triage(query);
    }

    public record SearchRequest(
            String text,
            @NotBlank String jurisdiction,
            Double latitude,
            Double longitude,
            Integer radiusMetres,
            TimeHorizon horizon,
            String language,
            Integer limit
    ) {}
}
