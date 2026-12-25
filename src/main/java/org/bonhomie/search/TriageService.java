package org.bonhomie.search;

import java.util.ArrayList;
import java.util.List;
import org.bonhomie.BonhomieProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Retrieval plus triage. Deliberately model-free: this layer must behave
 * identically whether or not an LLM is reachable, so the demo degrades to
 * honest keyword search rather than failing.
 */
@Service
public class TriageService {

    private static final Logger log = LoggerFactory.getLogger(TriageService.class);

    /** Below this many results we tell the user our coverage is thin rather than implying completeness. */
    private static final int THIN_COVERAGE_THRESHOLD = 3;

    private final ServiceSearchRepository repository;
    private final BonhomieProperties properties;

    public TriageService(ServiceSearchRepository repository, BonhomieProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public TriagedResults triage(ServiceSearchQuery query) {
        List<ServiceSearchHit> hits = repository.search(query, properties.search().defaultRadiusMetres());

        List<ServiceSearchHit> tonight = new ArrayList<>();
        List<ServiceSearchHit> thisWeek = new ArrayList<>();
        List<ServiceSearchHit> thisMonthPlus = new ArrayList<>();
        List<ServiceSearchHit> unclassified = new ArrayList<>();
        int dropped = 0;

        for (ServiceSearchHit hit : hits) {
            if (properties.requireCitations() && !hit.isCitable()) {
                dropped++;
                log.debug("Withholding uncitable service {} ({})", hit.serviceId(), hit.serviceName());
                continue;
            }
            switch (hit.horizon() == null ? "" : hit.horizon()) {
                case "TONIGHT"         -> tonight.add(hit);
                case "THIS_WEEK"       -> thisWeek.add(hit);
                case "THIS_MONTH_PLUS" -> thisMonthPlus.add(hit);
                default                -> unclassified.add(hit);
            }
        }

        TriagedResults results = new TriagedResults(
                tonight, thisWeek, thisMonthPlus, unclassified, dropped, null);

        return new TriagedResults(tonight, thisWeek, thisMonthPlus, unclassified, dropped,
                coverageNote(query, results.total()));
    }

    /**
     * Graceful degradation. In a thin jurisdiction we say so plainly - a
     * confident wrong answer is worse than an admitted gap.
     */
    private String coverageNote(ServiceSearchQuery query, int total) {
        if (total == 0) {
            return "We have no services indexed for %s matching this request. This is a gap in our coverage, not a statement that no help exists."
                    .formatted(query.jurisdiction());
        }
        if (total < THIN_COVERAGE_THRESHOLD) {
            return "Our coverage for %s is still limited. There may be services we have not indexed yet."
                    .formatted(query.jurisdiction());
        }
        return null;
    }
}
