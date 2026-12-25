package org.bonhomie.api;

import org.bonhomie.ingest.oruk.OrukIngestionService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Triggers an ingestion run.
 *
 * <p>An endpoint rather than a startup hook, so a demo can show the index
 * filling on command and so a run can be repeated without a restart. Ingestion
 * is idempotent, so calling this twice converges rather than duplicating.
 *
 * <p>Deliberately unauthenticated at this stage, which is fine while the app is
 * local-only and every write is derived from a public council feed. It must sit
 * behind authentication before this is deployed anywhere reachable.
 */
@RestController
@RequestMapping("/api/v1/admin/ingest")
public class IngestionController {

    private final OrukIngestionService orukIngestionService;

    public IngestionController(OrukIngestionService orukIngestionService) {
        this.orukIngestionService = orukIngestionService;
    }

    @PostMapping("/oruk")
    public OrukIngestionService.IngestionReport ingestOruk(
            @RequestParam(required = false) Integer pages) {
        return orukIngestionService.ingest(pages);
    }
}
