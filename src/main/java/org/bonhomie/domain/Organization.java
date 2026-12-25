package org.bonhomie.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * HSDS {@code Organization}: the body that provides services.
 *
 * <p>Carries the provenance block that every top-level record in this index
 * carries: verification status, when and how it was last verified, the source
 * URL and the exact excerpt a citation points at, a confidence score, and the
 * jurisdiction. Provenance is not part of HSDS; it is what makes the index
 * trustworthy, citable and safely filterable, and it is the defensible asset.
 *
 * <p>{@code jurisdiction} is ISO 3166-1 or 3166-2 and drives hard filtering, so
 * results can never cross into a legal regime the user cannot access.
 */
@Entity
@Table(name = "organization")
public class Organization {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String alternateName;

    @Column(columnDefinition = "text")
    private String description;

    private String email;
    private String website;
    private String legalStatus;
    private String taxId;
    private Integer yearIncorporated;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "verification_status", nullable = false)
    private VerificationStatus verificationStatus = VerificationStatus.AI_INFERRED;

    private Instant lastVerifiedAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "verified_by")
    private VerifiedBy verifiedBy;

    @Column(columnDefinition = "text")
    private String sourceUrl;

    @Column(columnDefinition = "text")
    private String sourceExcerpt;

    private BigDecimal confidence;

    @Column(nullable = false)
    private String jurisdiction;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "source_system")
    private String sourceSystem;

    @Column(name = "external_id")
    private String externalId;

    protected Organization() {}

    public Organization(String name, String jurisdiction) {
        this.name = name;
        this.jurisdiction = jurisdiction;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAlternateName() { return alternateName; }
    public void setAlternateName(String alternateName) { this.alternateName = alternateName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public String getLegalStatus() { return legalStatus; }
    public void setLegalStatus(String legalStatus) { this.legalStatus = legalStatus; }
    public String getTaxId() { return taxId; }
    public void setTaxId(String taxId) { this.taxId = taxId; }
    public Integer getYearIncorporated() { return yearIncorporated; }
    public void setYearIncorporated(Integer yearIncorporated) { this.yearIncorporated = yearIncorporated; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(VerificationStatus s) { this.verificationStatus = s; }
    public Instant getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(Instant t) { this.lastVerifiedAt = t; }
    public VerifiedBy getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(VerifiedBy v) { this.verifiedBy = v; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getSourceExcerpt() { return sourceExcerpt; }
    public void setSourceExcerpt(String sourceExcerpt) { this.sourceExcerpt = sourceExcerpt; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }
    public String getJurisdiction() { return jurisdiction; }
    public void setJurisdiction(String jurisdiction) { this.jurisdiction = jurisdiction; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public String getSourceSystem() { return sourceSystem; }
    public void setSourceSystem(String sourceSystem) { this.sourceSystem = sourceSystem; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
}
