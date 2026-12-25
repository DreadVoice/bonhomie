package org.bonhomie.search;

import java.util.ArrayList;
import java.util.List;
import org.bonhomie.BonhomieProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Retrieval plus triage into time horizons.
 *
 * <p>Deliberately model-free. This layer must behave identically whether or not
 * an LLM is reachable, so the product degrades to honest keyword search rather
 * than failing outright.
 *
 * <p>Two rules are enforced here rather than asked for in a prompt. Any result
 * lacking a source excerpt is withheld and counted, so the gap in the index is
 * reported rather than hidden. And a thin or empty jurisdiction returns an
 * explicit coverage note, because a confident wrong answer is worse than an
 * admitted gap.
 */
@Service
public class TriageService {

    private static final Logger log = LoggerFactory.getLogger(TriageService.class);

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

        int total = tonight.size() + thisWeek.size() + thisMonthPlus.size() + unclassified.size();

        return new TriagedResults(tonight, thisWeek, thisMonthPlus, unclassified, dropped,
                coverageNote(query, total));
    }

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
