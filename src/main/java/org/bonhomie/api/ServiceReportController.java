package org.bonhomie.api;

import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/**
 * One-tap "this is wrong" or "this place is closed".
 *
 * <p>A closure report takes effect immediately rather than waiting for review,
 * because a stale listing costs someone a wasted journey they may not be able
 * to afford. Every other report kind is recorded and queued for a human.
 *
 * <p>{@code kind} is one of closed, wrong_hours, wrong_address, not_eligible or
 * other.
 */
@RestController
@RequestMapping("/api/v1/services")
public class ServiceReportController {

    private static final String CLOSED = "closed";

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

        if (CLOSED.equals(request.kind())) {
            jdbc.sql("UPDATE service SET verification_status = 'REPORTED_CLOSED' WHERE id = :id")
                    .param("id", serviceId)
                    .update();
        }
    }

    public record ReportRequest(@NotBlank String kind, String note) {}
}
