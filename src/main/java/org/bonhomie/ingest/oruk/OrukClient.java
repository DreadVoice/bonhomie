package org.bonhomie.ingest.oruk;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads pages from a council's Open Referral UK feed.
 *
 * <p>Uses its own Jackson 3 {@link ObjectMapper} configured for snake_case
 * rather than the application's, because the wire format is the council's, not
 * ours, and coupling the two means a future change to our own JSON silently
 * breaks ingestion. Jackson 3 carries {@code java.time} support in its core, so
 * no date module needs registering.
 *
 * <p>Sends no identifying information. This is a public open-data endpoint
 * belonging to a third party, so requests carry a generic client name and
 * nothing about the user or the project.
 */
@Component
public class OrukClient {

    private static final Logger log = LoggerFactory.getLogger(OrukClient.class);

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final ObjectMapper mapper = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final OrukProperties properties;

    public OrukClient(OrukProperties properties) {
        this.properties = properties;
    }

    public Oruk.Page fetchPage(int page) throws IOException, InterruptedException {
        URI uri = URI.create("%s/services?page=%d&per_page=%d"
                .formatted(properties.baseUrl(), page, properties.perPage()));

        log.info("Fetching ORUK page {} from {}", page, properties.sourceSystem());

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(45))
                .header("Accept", "application/json")
                .header("User-Agent", "bonhomie-service-index/0.1 (open referral ingestion)")
                .GET()
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException("ORUK feed returned HTTP %d for page %d".formatted(response.statusCode(), page));
        }

        return mapper.readValue(response.body(), Oruk.Page.class);
    }
}
