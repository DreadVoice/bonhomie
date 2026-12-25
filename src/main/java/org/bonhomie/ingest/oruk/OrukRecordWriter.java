package org.bonhomie.ingest.oruk;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.bonhomie.domain.EligibilityRule;
import org.bonhomie.domain.Location;
import org.bonhomie.domain.Organization;
import org.bonhomie.domain.ServiceRecord;
import org.bonhomie.domain.VerificationStatus;
import org.bonhomie.domain.VerifiedBy;
import org.bonhomie.repo.LocationRepository;
import org.bonhomie.repo.OrganizationRepository;
import org.bonhomie.repo.ServiceRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes one Open Referral UK service into the HSDS index.
 *
 * <p>A separate bean from the orchestrator on purpose. Spring applies
 * {@code @Transactional} through a proxy, so a self-invoked method on the same
 * bean gets no transaction at all; the per-record isolation this class exists
 * to provide would silently not happen. Each write commits independently, so
 * one malformed record in a feed of thousands cannot roll back a whole run.
 *
 * <p>Provenance: records from a council's own feed are stamped
 * {@code VERIFIED} by {@code PARTNER_FEED}, with {@code lastVerifiedAt} taken
 * from the feed's own {@code updated_at} rather than from ingestion time. The
 * council is the authoritative publisher, so claiming our own clock as the
 * verification date would overstate freshness.
 *
 * <p>{@code horizon} is deliberately left null. Nothing in an ORUK feed states
 * urgency, and guessing it would risk mixing a crisis service into a list of
 * long-term provision, which is the one thing triage exists to prevent.
 *
 * <p>{@code sourceExcerpt} is the service description, the text a citation
 * points at. Where a council publishes no description the excerpt stays null
 * and the search layer withholds the record. That is intended: it makes a real
 * gap in a real feed visible rather than papering over it.
 *
 * <p>Idempotency comes from (source_system, external_id). Child rows with no
 * natural key of their own, phones and schedules, are deleted and rewritten per
 * service, so re-ingesting converges rather than accumulating duplicates.
 *
 * <p>Parents are saved with {@code saveAndFlush}. The child rows are written
 * through {@link JdbcClient} rather than JPA, and Hibernate defers its inserts
 * until flush, so without an explicit flush every foreign key reference to a
 * service or location fails inside the same transaction.
 */
@Component
public class OrukRecordWriter {

    private static final int EXCERPT_MAX_CHARS = 400;

    private final OrganizationRepository organizations;
    private final ServiceRepository services;
    private final LocationRepository locations;
    private final JdbcClient jdbc;
    private final OrukProperties properties;

    public OrukRecordWriter(OrganizationRepository organizations,
                            ServiceRepository services,
                            LocationRepository locations,
                            JdbcClient jdbc,
                            OrukProperties properties) {
        this.organizations = organizations;
        this.services = services;
        this.locations = locations;
        this.jdbc = jdbc;
        this.properties = properties;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean write(Oruk.Service source) {
        if (source.id() == null || source.name() == null || source.name().isBlank()) {
            throw new IllegalArgumentException("service has no id or name");
        }

        Organization organization = upsertOrganization(source.organisation(), source.id());
        ServiceRecord service = upsertService(source, organization);

        if (source.locations() != null) {
            for (Oruk.Location location : source.locations()) {
                Location stored = upsertLocation(location, organization);
                if (stored != null) {
                    linkServiceToLocation(service.getId(), stored.getId());
                }
            }
        }

        rewritePhones(service.getId(), source.contacts());
        rewriteSchedules(service.getId(), source.regularSchedules());
        linkTaxonomies(service.getId(), source.taxonomies());

        return service.getSourceExcerpt() != null;
    }

    private Organization upsertOrganization(Oruk.Organisation source, Long fallbackId) {
        String externalId = String.valueOf(source != null && source.id() != null ? source.id() : "service-" + fallbackId);
        String name = source != null && source.name() != null && !source.name().isBlank()
                ? source.name()
                : "Unnamed provider";

        Organization organization = organizations
                .findBySourceSystemAndExternalId(properties.sourceSystem(), externalId)
                .orElseGet(() -> new Organization(name, properties.jurisdiction()));

        organization.setName(name);
        organization.setJurisdiction(properties.jurisdiction());
        organization.setSourceSystem(properties.sourceSystem());
        organization.setExternalId(externalId);
        if (source != null) {
            organization.setDescription(source.description());
            organization.setEmail(source.email());
            organization.setWebsite(source.url());
        }
        organization.setVerificationStatus(VerificationStatus.VERIFIED);
        organization.setVerifiedBy(VerifiedBy.PARTNER_FEED);
        organization.setSourceUrl(recordUrl(externalId, "organizations"));

        return organizations.saveAndFlush(organization);
    }

    private ServiceRecord upsertService(Oruk.Service source, Organization organization) {
        String externalId = String.valueOf(source.id());

        ServiceRecord service = services
                .findBySourceSystemAndExternalId(properties.sourceSystem(), externalId)
                .orElseGet(() -> new ServiceRecord(organization, source.name(), properties.jurisdiction()));

        service.setOrganization(organization);
        service.setName(source.name());
        service.setDescription(source.description());
        service.setUrl(source.url());
        service.setJurisdiction(properties.jurisdiction());
        service.setSourceSystem(properties.sourceSystem());
        service.setExternalId(externalId);
        service.setStatus(source.status() != null ? source.status() : "active");
        service.setApplicationProcess(Boolean.TRUE.equals(source.needsReferral())
                ? "A referral is required to access this service." : null);
        service.setFeesDescription(feesDescription(source.free()));
        service.setEmail(firstEmail(source.contacts()));

        service.setVerificationStatus(VerificationStatus.VERIFIED);
        service.setVerifiedBy(VerifiedBy.PARTNER_FEED);
        service.setLastVerifiedAt(source.updatedAt());
        service.setSourceUrl(recordUrl(externalId, "services"));
        service.setSourceExcerpt(excerpt(source.description()));
        service.setConfidence(new BigDecimal("0.95"));

        service.getEligibilityRules().clear();
        addAgeRule(service, source.minAge(), "gte", "Minimum age %d.");
        addAgeRule(service, source.maxAge(), "lte", "Maximum age %d.");

        return services.saveAndFlush(service);
    }

    private void addAgeRule(ServiceRecord service, Integer age, String operator, String template) {
        if (age == null) {
            return;
        }
        EligibilityRule rule = new EligibilityRule(service, "age", operator, template.formatted(age));
        rule.setValue(String.valueOf(age));
        rule.setUnit("years");
        rule.setSourceExcerpt(service.getSourceExcerpt());
        rule.setConfidence(new BigDecimal("0.95"));
        service.getEligibilityRules().add(rule);
    }

    private Location upsertLocation(Oruk.Location source, Organization organization) {
        if (source == null || source.id() == null) {
            return null;
        }
        String externalId = String.valueOf(source.id());

        Location location = locations
                .findBySourceSystemAndExternalId(properties.sourceSystem(), externalId)
                .orElseGet(() -> new Location(organization, properties.jurisdiction()));

        location.setOrganization(organization);
        location.setJurisdiction(properties.jurisdiction());
        location.setSourceSystem(properties.sourceSystem());
        location.setExternalId(externalId);
        location.setName(source.name());
        location.setAddress1(source.address1());
        location.setCity(source.city());
        location.setStateProvince(source.stateProvince());
        location.setPostalCode(source.postalCode());
        location.setCountry(source.country() != null ? source.country() : "GB");
        if (source.geometry() != null) {
            location.setLatitude(source.geometry().latitude());
            location.setLongitude(source.geometry().longitude());
        }
        location.setVerificationStatus(VerificationStatus.VERIFIED);
        location.setVerifiedBy(VerifiedBy.PARTNER_FEED);
        location.setSourceUrl(recordUrl(externalId, "locations"));

        return locations.saveAndFlush(location);
    }

    private void linkServiceToLocation(UUID serviceId, UUID locationId) {
        jdbc.sql("""
                INSERT INTO service_at_location (service_id, location_id)
                VALUES (:serviceId, :locationId)
                ON CONFLICT (service_id, location_id) DO NOTHING
                """)
                .param("serviceId", serviceId)
                .param("locationId", locationId)
                .update();
    }

    private void rewritePhones(UUID serviceId, List<Oruk.Contact> contacts) {
        jdbc.sql("DELETE FROM phone WHERE service_id = :serviceId").param("serviceId", serviceId).update();
        if (contacts == null) {
            return;
        }
        for (Oruk.Contact contact : contacts) {
            if (contact.phone() == null || contact.phone().isBlank()) {
                continue;
            }
            jdbc.sql("""
                    INSERT INTO phone (service_id, number, type, description)
                    VALUES (:serviceId, :number, 'voice', :description)
                    """)
                    .param("serviceId", serviceId)
                    .param("number", contact.phone().trim())
                    .param("description", blankToNull(contact.title()))
                    .update();
        }
    }

    private void rewriteSchedules(UUID serviceId, List<Oruk.Schedule> schedules) {
        jdbc.sql("DELETE FROM schedule WHERE service_id = :serviceId").param("serviceId", serviceId).update();
        if (schedules == null) {
            return;
        }
        for (Oruk.Schedule schedule : schedules) {
            jdbc.sql("""
                    INSERT INTO schedule (service_id, opens_at, closes_at, byday, description)
                    VALUES (:serviceId, CAST(:opensAt AS time), CAST(:closesAt AS time),
                            CAST(:byday AS text), CAST(:description AS text))
                    """)
                    .param("serviceId", serviceId)
                    .param("opensAt", blankToNull(schedule.opensAt()))
                    .param("closesAt", blankToNull(schedule.closesAt()))
                    .param("byday", blankToNull(schedule.byday() != null ? schedule.byday() : schedule.weekday()))
                    .param("description", blankToNull(schedule.description()))
                    .update();
        }
    }

    private void linkTaxonomies(UUID serviceId, List<Oruk.Taxonomy> taxonomies) {
        if (taxonomies == null) {
            return;
        }
        for (Oruk.Taxonomy taxonomy : taxonomies) {
            if (taxonomy.slug() == null || taxonomy.slug().isBlank()) {
                continue;
            }
            String code = properties.sourceSystem() + ":" + taxonomy.slug();
            jdbc.sql("""
                    INSERT INTO taxonomy_term (code, name, taxonomy)
                    VALUES (:code, :name, 'oruk')
                    ON CONFLICT (code) DO NOTHING
                    """)
                    .param("code", code)
                    .param("name", taxonomy.name() != null ? taxonomy.name() : taxonomy.slug())
                    .update();

            jdbc.sql("""
                    INSERT INTO service_taxonomy (service_id, taxonomy_term_id)
                    SELECT :serviceId, id FROM taxonomy_term WHERE code = :code
                    ON CONFLICT DO NOTHING
                    """)
                    .param("serviceId", serviceId)
                    .param("code", code)
                    .update();
        }
    }

    private String recordUrl(String externalId, String collection) {
        return "%s/%s/%s".formatted(properties.baseUrl(), collection, externalId);
    }

    private String excerpt(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        String cleaned = description.replaceAll("\\s+", " ").trim();
        return cleaned.length() <= EXCERPT_MAX_CHARS ? cleaned : cleaned.substring(0, EXCERPT_MAX_CHARS) + "...";
    }

    private String feesDescription(Boolean free) {
        if (free == null) {
            return null;
        }
        return Boolean.TRUE.equals(free) ? "Free." : "There may be a charge for this service.";
    }

    private String firstEmail(List<Oruk.Contact> contacts) {
        if (contacts == null) {
            return null;
        }
        return contacts.stream()
                .map(Oruk.Contact::email)
                .filter(email -> email != null && !email.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void pause() {
        try {
            Thread.sleep(properties.pauseMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

}
