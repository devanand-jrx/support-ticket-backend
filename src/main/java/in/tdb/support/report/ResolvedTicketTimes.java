package in.tdb.support.report;

import in.tdb.support.ticket.Priority;
import java.time.Duration;
import java.time.Instant;

public record ResolvedTicketTimes(Priority priority, Instant createdAt, Instant resolutionDueAt, Instant resolvedAt) {

    boolean withinTarget() {
        return !resolvedAt.isAfter(resolutionDueAt);
    }

    Duration resolutionTime() {
        return Duration.between(createdAt, resolvedAt);
    }
}
