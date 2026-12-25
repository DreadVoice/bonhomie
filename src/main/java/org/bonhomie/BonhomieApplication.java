package org.bonhomie;

import java.time.ZoneOffset;
import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.bonhomie.ingest.oruk.OrukProperties;
import org.bonhomie.security.AdminSecurityProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Bonhomie, a universal front door to public and NGO services.
 *
 * <p>Architecture: one universal intake and reasoning layer over pluggable,
 * jurisdiction-specific service indexes stored in HSDS (Open Referral) form.
 * Adding a country is an integration, not a rewrite.
 *
 * <p>{@code main} normalises the default time zone to UTC before any JDBC
 * connection is opened, for two reasons. A service index spanning jurisdictions
 * should store UTC regardless of the host's locale, and Windows JVMs report
 * legacy zone aliases such as {@code Asia/Calcutta} in the connection startup
 * packet, which PostgreSQL 17 rejects outright.
 */
@SpringBootApplication
@EnableConfigurationProperties({BonhomieProperties.class, OrukProperties.class,
        AdminSecurityProperties.class})
public class BonhomieApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone(ZoneOffset.UTC));
        SpringApplication.run(BonhomieApplication.class, args);
    }
}
