package org.bonhomie.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * HSDS {@code Service}: a single thing a person can actually receive.
 *
 * <p>Named {@code ServiceRecord} so it does not read like a Spring
 * {@code @Service} bean; the table is still {@code service}.
 *
 * <p>Two fields are Bonhomie additions rather than HSDS. {@code horizon} is the
 * triage axis that separates tonight's bed from this year's housing
 * application, and {@code languages} drives the language-match term in
 * retrieval ranking.
 *
 * <p>{@code sourceExcerpt} holds the exact sentence a citation points at.
 * {@link #isCitable()} is the gate: no excerpt and no source URL means the
 * search layer withholds the record rather than rendering an unsourced claim.
 */
@Entity
@Table(name = "service")
public class ServiceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(nullable = false)
    private String name;

    private String alternateName;

    @Column(columnDefinition = "text") private String description;

    private String url;
    private String email;

    @Column(nullable = false)
    private String status = "active";

    @Column(columnDefinition = "text") private String applicationProcess;
    @Column(columnDefinition = "text") private String feesDescription;
    @Column(columnDefinition = "text") private String accreditations;
    private LocalDate assuredDate;
    private String waitTime;
    @Column(columnDefinition = "text") private String alert;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "horizon")
    private TimeHorizon horizon;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "languages", nullable = false)
    private String[] languages = new String[0];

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

    @OneToMany(mappedBy = "service", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EligibilityRule> eligibilityRules = new ArrayList<>();

    @OneToMany(mappedBy = "service", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RequiredDocument> requiredDocuments = new ArrayList<>();

    protected ServiceRecord() {}

    public ServiceRecord(Organization organization, String name, String jurisdiction) {
        this.organization = organization;
        this.name = name;
        this.jurisdiction = jurisdiction;
    }

    public boolean isCitable() {
        return sourceExcerpt != null && !sourceExcerpt.isBlank() && sourceUrl != null;
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public void setOrganization(Organization o) { this.organization = o; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAlternateName() { return alternateName; }
    public void setAlternateName(String a) { this.alternateName = a; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getApplicationProcess() { return applicationProcess; }
    public void setApplicationProcess(String a) { this.applicationProcess = a; }
    public String getFeesDescription() { return feesDescription; }
    public void setFeesDescription(String f) { this.feesDescription = f; }
    public String getAccreditations() { return accreditations; }
    public void setAccreditations(String a) { this.accreditations = a; }
    public LocalDate getAssuredDate() { return assuredDate; }
    public void setAssuredDate(LocalDate d) { this.assuredDate = d; }
    public String getWaitTime() { return waitTime; }
    public void setWaitTime(String w) { this.waitTime = w; }
    public String getAlert() { return alert; }
    public void setAlert(String alert) { this.alert = alert; }
    public TimeHorizon getHorizon() { return horizon; }
    public void setHorizon(TimeHorizon h) { this.horizon = h; }
    public String[] getLanguages() { return languages; }
    public void setLanguages(String[] languages) { this.languages = languages; }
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
    public List<EligibilityRule> getEligibilityRules() { return eligibilityRules; }
    public List<RequiredDocument> getRequiredDocuments() { return requiredDocuments; }

    public String getSourceSystem() { return sourceSystem; }
    public void setSourceSystem(String sourceSystem) { this.sourceSystem = sourceSystem; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
}
