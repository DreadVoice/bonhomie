package org.bonhomie.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A crisis escalation target.
 *
 * <p>Looked up before retrieval and returned directly, never routed through a
 * model. Suicide risk, domestic violence, child endangerment and medical
 * emergencies take this path, and a wrong answer here is the one genuinely
 * catastrophic failure mode this system has.
 *
 * <p>{@link #isUsable()} filters placeholder rows out. Returning a half-filled
 * record to someone in crisis is worse than returning nothing at all.
 */
@Entity
@Table(name = "emergency_contact")
public class EmergencyContact {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String jurisdiction;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String name;

    private String number;
    private String sms;
    private String url;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private String[] languages = new String[0];

    private String hours;
    private Instant lastVerifiedAt;

    protected EmergencyContact() {}

    public UUID getId() { return id; }
    public String getJurisdiction() { return jurisdiction; }
    public String getCategory() { return category; }
    public String getName() { return name; }
    public String getNumber() { return number; }
    public String getSms() { return sms; }
    public String getUrl() { return url; }
    public String[] getLanguages() { return languages; }
    public String getHours() { return hours; }
    public Instant getLastVerifiedAt() { return lastVerifiedAt; }

    public boolean isUsable() {
        return (number != null && !number.isBlank()) || (sms != null && !sms.isBlank()) || (url != null && !url.isBlank());
    }
}
