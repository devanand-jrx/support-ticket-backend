package in.tdb.support.report;

import in.tdb.support.ticket.Priority;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SlaReportService {

    private final SlaReportQueries queries;
    private final ZoneId businessZone;

    public SlaReportService(SlaReportQueries queries, ZoneId businessZone) {
        this.queries = queries;
        this.businessZone = businessZone;
    }

    @Transactional(readOnly = true)
    public SlaReport forDate(LocalDate date) {
        Instant dayStart = date.atStartOfDay(businessZone).toInstant();
        Instant nextDayStart = date.plusDays(1).atStartOfDay(businessZone).toInstant();
        List<ResolvedTicketTimes> resolved = queries.resolvedBetween(dayStart, nextDayStart);

        List<PrioritySla> byPriority = Arrays.stream(Priority.values())
                .sorted(Comparator.comparingInt(Priority::rank).reversed())
                .map(priority -> summarise(priority, resolved))
                .toList();
        long withinTarget = resolved.stream().filter(ResolvedTicketTimes::withinTarget).count();
        return new SlaReport(date, byPriority, resolved.size(), withinTarget, resolved.size() - withinTarget,
                averageWholeMinutes(resolved));
    }

    private static PrioritySla summarise(Priority priority, List<ResolvedTicketTimes> resolved) {
        List<ResolvedTicketTimes> mine = resolved.stream().filter(t -> t.priority() == priority).toList();
        long withinTarget = mine.stream().filter(ResolvedTicketTimes::withinTarget).count();
        return new PrioritySla(priority, mine.size(), withinTarget, mine.size() - withinTarget);
    }

    private static Long averageWholeMinutes(List<ResolvedTicketTimes> resolved) {
        if (resolved.isEmpty()) {
            return null;
        }
        Duration total = resolved.stream().map(ResolvedTicketTimes::resolutionTime).reduce(Duration.ZERO, Duration::plus);
        return total.dividedBy(resolved.size()).toMinutes();
    }
}
