package org.bonhomie.domain;

/**
 * The product's core triage axis. Someone with nowhere to sleep tonight must
 * never be shown a 90-day housing application in the same list.
 */
public enum TimeHorizon {
    TONIGHT,
    THIS_WEEK,
    THIS_MONTH_PLUS
}
