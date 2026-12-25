package org.bonhomie.search;

import java.util.List;

/**
 * Results split by time horizon.
 *
 * <p>Crisis and bureaucracy are never mixed in one list: a person with nowhere
 * to sleep cannot read a list that interleaves a bed available at 21:00 with a
 * 90-day housing application.
 *
 * @param droppedUncitable how many retrieved rows were withheld for lacking a
 *                         source excerpt, surfaced rather than hidden so the
 *                         gap in the index stays visible
 * @param coverageNote     an explicit statement when coverage is thin or empty,
 *                         because a confident wrong answer is worse than an
 *                         admitted gap
 */
public record TriagedResults(
        List<ServiceSearchHit> tonight,
        List<ServiceSearchHit> thisWeek,
        List<ServiceSearchHit> thisMonthPlus,
        List<ServiceSearchHit> unclassified,
        int droppedUncitable,
        String coverageNote
) {
    public int total() {
        return tonight.size() + thisWeek.size() + thisMonthPlus.size() + unclassified.size();
    }
}
