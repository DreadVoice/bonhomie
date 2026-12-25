package org.bonhomie.domain;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * A document an applicant must produce.
 *
 * <p>Finding the service is roughly 20% of the work; the rest is knowing which
 * documents are needed and what to do without them. {@code alternatives} is
 * often the difference-maker, because the people who most need a service are
 * the ones least likely to hold a standard address or income proof.
 */
@Entity
@Table(name = "required_document")
public class RequiredDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private ServiceRecord service;

    @Column(nullable = false)
    private String document;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false)
    private boolean mandatory = true;

    @Column(columnDefinition = "text")
    private String alternatives;

    @Column(columnDefinition = "text")
    private String sourceExcerpt;

    protected RequiredDocument() {}

    public RequiredDocument(ServiceRecord service, String document) {
        this.service = service;
        this.document = document;
    }

    public UUID getId() { return id; }
    public ServiceRecord getService() { return service; }
    public void setService(ServiceRecord s) { this.service = s; }
    public String getDocument() { return document; }
    public void setDocument(String d) { this.document = d; }
    public String getDescription() { return description; }
    public void setDescription(String d) { this.description = d; }
    public boolean isMandatory() { return mandatory; }
    public void setMandatory(boolean m) { this.mandatory = m; }
    public String getAlternatives() { return alternatives; }
    public void setAlternatives(String a) { this.alternatives = a; }
    public String getSourceExcerpt() { return sourceExcerpt; }
    public void setSourceExcerpt(String s) { this.sourceExcerpt = s; }
}
