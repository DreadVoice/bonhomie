package org.bonhomie.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Eligibility as a structured predicate rather than prose.
 *
 * <p>This lets retrieval filter before the model reasons, and lets the reasoner
 * answer honestly with "likely eligible, pending proof of income" instead of
 * guessing. {@code attribute} is one of age, income_monthly, household_size,
 * residency, category or status; {@code operator} is one of lt, lte, gt, gte,
 * eq, in or exists. {@code description} is the plain-language form shown to the
 * user, and {@code sourceExcerpt} is the clause it was derived from.
 */
@Entity
@Table(name = "eligibility_rule")
public class EligibilityRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private ServiceRecord service;

    @Column(nullable = false)
    private String attribute;

    @Column(nullable = false)
    private String operator;

    private String value;
    private String unit;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Column(columnDefinition = "text")
    private String sourceExcerpt;

    private BigDecimal confidence;

    protected EligibilityRule() {}

    public EligibilityRule(ServiceRecord service, String attribute, String operator, String description) {
        this.service = service;
        this.attribute = attribute;
        this.operator = operator;
        this.description = description;
    }

    public UUID getId() { return id; }
    public ServiceRecord getService() { return service; }
    public void setService(ServiceRecord s) { this.service = s; }
    public String getAttribute() { return attribute; }
    public void setAttribute(String a) { this.attribute = a; }
    public String getOperator() { return operator; }
    public void setOperator(String o) { this.operator = o; }
    public String getValue() { return value; }
    public void setValue(String v) { this.value = v; }
    public String getUnit() { return unit; }
    public void setUnit(String u) { this.unit = u; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public String getSourceExcerpt() { return sourceExcerpt; }
    public void setSourceExcerpt(String s) { this.sourceExcerpt = s; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal c) { this.confidence = c; }
}
