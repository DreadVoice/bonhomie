package org.bonhomie.api;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/**
 * One-tap "this is wrong / this place is closed". The report downweights the
 * listing immediately rather than waiting for review, because a stale listing
 * costs someone a wasted journey.
 */
@RestController
@RequestMapping("/api/v1/services")
public class ServiceReportController {

    private final JdbcClient jdbc;

    public ServiceReportController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping("/{serviceId}/reports")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Transactional
    public void report(@PathVariable UUID serviceId, @RequestBody ReportRequest request) {
        jdbc.sql("INSERT INTO service_report (service_id, kind, note) VALUES (:id, :kind, :note)")
                .param("id", serviceId)
                .param("kind", request.kind())
                .param("note", request.note())
                .update();

        // A closure report takes effect at once; everything else is queued for review.
        if ("closed".equals(request.kind())) {
            jdbc.sql("UPDATE service SET verification_status = 'REPORTED_CLOSED' WHERE id = :id")
                    .param("id", serviceId)
                    .update();
        }
    }

    /** kind: closed | wrong_hours | wrong_address | not_eligible | other */
    public record ReportRequest(@NotBlank String kind, String note) {}
}
