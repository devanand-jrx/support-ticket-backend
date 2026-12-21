package in.tdb.support.ticket;

import in.tdb.support.common.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketResolution {

    private final TicketRepository tickets;
    private final Clock clock;
    private final ZoneId businessZone;

    public TicketResolution(TicketRepository tickets, Clock clock, ZoneId businessZone) {
        this.tickets = tickets;
        this.clock = clock;
        this.businessZone = businessZone;
    }

    @Transactional
    public TicketResponse resolve(Long ticketId, String resolutionNote) {
        Instant resolvedAt = clock.instant().truncatedTo(ChronoUnit.MICROS);
        int resolved = tickets.resolveIfInProgress(ticketId, resolutionNote, resolvedAt,
                TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED);
        Ticket ticket = tickets.findById(ticketId).orElseThrow(() -> ApiException.notFound("Ticket", ticketId));
        if (resolved == 0) {
            rejectUnlessRetry(ticket, resolutionNote);
        }
        return TicketResponse.from(ticket, businessZone);
    }

    private static void rejectUnlessRetry(Ticket ticket, String resolutionNote) {
        if (ticket.getStatus() == TicketStatus.RESOLVED) {
            if (!ticket.getResolutionNote().equals(resolutionNote)) {
                throw ApiException.conflict("TICKET_ALREADY_RESOLVED",
                        "Ticket " + ticket.getId() + " was already resolved at " + ticket.getResolvedAt());
            }
            return;
        }
        throw ApiException.conflict("TICKET_NOT_IN_PROGRESS",
                "Ticket " + ticket.getId() + " is " + ticket.getStatus() + "; only IN_PROGRESS tickets can be resolved");
    }
}
