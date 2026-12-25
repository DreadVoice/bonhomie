package org.bonhomie.domain;

/**
 * How a record was last verified. Phone and email checks carry the most weight
 * in a pitch and in practice, because they are the ones a directory cannot fake.
 */
public enum VerifiedBy {
    HUMAN_CALL,
    HUMAN_EMAIL,
    HUMAN_VISIT,
    AI_RECHECK,
    PARTNER_FEED
}
