package org.bonhomie.search;

import org.bonhomie.domain.TimeHorizon;

/**
 * A resolved search request.
 *
 * <p>{@code jurisdiction} is mandatory and applied as a hard filter. Showing
 * someone a service in a legal regime they cannot access wastes a trip they may
 * not be able to afford, so it is never a ranking signal.
 */
public record ServiceSearchQuery(
        String text,
        String jurisdiction,
        Double latitude,
        Double longitude,
        Integer radiusMetres,
        TimeHorizon horizon,
        String language,
        int limit
) {
    public boolean hasGeo() {
        return latitude != null && longitude != null;
    }

    public boolean hasText() {
        return text != null && !text.isBlank();
    }
}
