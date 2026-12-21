package in.tdb.support.report;

import in.tdb.support.ticket.Ticket;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface SlaReportQueries extends Repository<Ticket, Long> {

    @Query("select new in.tdb.support.report.ResolvedTicketTimes(t.priority, t.createdAt, t.resolutionDueAt, t.resolvedAt) "
            + "from Ticket t where t.resolvedAt >= :from and t.resolvedAt < :to")
    List<ResolvedTicketTimes> resolvedBetween(Instant from, Instant to);
}
