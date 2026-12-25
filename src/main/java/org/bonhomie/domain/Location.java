package org.bonhomie.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * HSDS {@code Location}: where a service is physically delivered.
 *
 * <p>Latitude and longitude are plain doubles on purpose. The PostGIS
 * {@code geo} column is a generated column used by native radius queries, so
 * hibernate-spatial is not needed in the JPA layer and the entity stays simple.
 *
 * <p>Carries the same provenance block as the other top-level records.
 */
@Entity
@Table(name = "location")
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id")
    private Organization organization;

    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "text")
    private String transportation;

    private Double latitude;
    private Double longitude;

    @Column(name = "address_1") private String address1;
    @Column(name = "address_2") private String address2;
    private String city;
    private String region;
    private String stateProvince;
    private String postalCode;
    private String country;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "verification_status", nullable = false)
    private VerificationStatus verificationStatus = VerificationStatus.AI_INFERRED;

    private Instant lastVerifiedAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "verified_by")
    private VerifiedBy verifiedBy;

    @Column(columnDefinition = "text") private String sourceUrl;
    @Column(columnDefinition = "text") private String sourceExcerpt;
    private BigDecimal confidence;

    @Column(nullable = false) private String jurisdiction;

    @Column(nullable = false, updatable = false) private Instant createdAt = Instant.now();
    @Column(nullable = false) private Instant updatedAt = Instant.now();

    @Column(name = "source_system")
    private String sourceSystem;

    @Column(name = "external_id")
    private String externalId;

    protected Location() {}

    public Location(Organization organization, String jurisdiction) {
        this.organization = organization;
        this.jurisdiction = jurisdiction;
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public String getTransportation() { return transportation; }
    public void setTransportation(String t) { this.transportation = t; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getAddress1() { return address1; }
    public void setAddress1(String a) { this.address1 = a; }
    public String getAddress2() { return address2; }
    public void setAddress2(String a) { this.address2 = a; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getStateProvince() { return stateProvince; }
    public void setStateProvince(String s) { this.stateProvince = s; }
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String p) { this.postalCode = p; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus s) { this.verificationStatus = s; }
    public Instant getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(Instant t) { this.lastVerifiedAt = t; }
    public VerifiedBy getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(VerifiedBy v) { this.verifiedBy = v; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String s) { this.sourceUrl = s; }
    public String getSourceExcerpt() { return sourceExcerpt; }
    public void setSourceExcerpt(String s) { this.sourceExcerpt = s; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal c) { this.confidence = c; }
    public String getJurisdiction() { return jurisdiction; }
    public void setJurisdiction(String j) { this.jurisdiction = j; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public String getSourceSystem() { return sourceSystem; }
    public void setSourceSystem(String sourceSystem) { this.sourceSystem = sourceSystem; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
}
