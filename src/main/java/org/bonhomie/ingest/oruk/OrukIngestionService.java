package org.bonhomie.ingest.oruk;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Orchestrates a run over a council's Open Referral UK feed.
 *
 * <p>Walks pages, hands each record to {@link OrukRecordWriter}, and counts
 * outcomes. A single bad record is logged and skipped rather than aborting the
 * run, because a feed of several thousand council-maintained records will
 * always contain some that are incomplete.
 *
 * <p>Pauses between pages. This is somebody else's public open-data endpoint,
 * and a hackathon ingest has no business hammering it.
 *
 * <p>{@code withoutExcerpt} is reported rather than hidden. It is the count of
 * genuinely citable records the feed could not support, and it is the honest
 * measure of how much of a council's directory is usable by a system that
 * refuses to make uncited claims.
 */
@Service
public class OrukIngestionService {

    private static final Logger log = LoggerFactory.getLogger(OrukIngestionService.class);

    private final OrukClient client;
    private final OrukRecordWriter writer;
    private final OrukProperties properties;

    public OrukIngestionService(OrukClient client, OrukRecordWriter writer, OrukProperties properties) {
        this.client = client;
        this.writer = writer;
        this.properties = properties;
    }

    public IngestionReport ingest(Integer pageLimit) {
        int maxPages = pageLimit != null ? pageLimit : properties.maxPages();
        int ingested = 0;
        int failed = 0;
        int withoutExcerpt = 0;
        int totalAvailable = 0;
        int pagesRead = 0;

        for (int page = 1; page <= maxPages; page++) {
            Oruk.Page body;
            try {
                body = client.fetchPage(page);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("ORUK ingestion interrupted on page {}", page);
                break;
            } catch (Exception e) {
                log.error("Failed to fetch ORUK page {}: {}", page, e.toString());
                failed++;
                break;
            }

            pagesRead++;
            totalAvailable = body.totalElementsOrZero();

            if (body.content() == null || body.content().isEmpty()) {
                break;
            }

            for (Oruk.Service service : body.content()) {
                try {
                    if (!writer.write(service)) {
                        withoutExcerpt++;
                    }
                    ingested++;
                } catch (Exception e) {
                    failed++;
                    log.warn("Skipping ORUK service {}: {}", service.id(), e.toString());
                }
            }

            if (body.isLastPage()) {
                break;
            }

            pause();
        }

        IngestionReport report = new IngestionReport(
                properties.sourceSystem(), properties.jurisdiction(),
                pagesRead, ingested, failed, withoutExcerpt, totalAvailable);
        log.info("ORUK ingestion complete: {}", report);
        return report;
    }

    private void pause() {
        try {
            Thread.sleep(properties.pauseMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public record IngestionReport(
            String sourceSystem,
            String jurisdiction,
            int pagesRead,
            int ingested,
            int failed,
            int withoutExcerpt,
            int totalAvailableInFeed
    ) {}
}
