package in.tdb.support.ticket;

import java.time.OffsetDateTime;
import java.time.ZoneId;

public record TicketSummary(Long id, String employeeEmail, Long categoryId, String subject, Priority priority,
                            TicketStatus status, Long assignedAgentId, OffsetDateTime createdAt,
                            OffsetDateTime resolutionDueAt) {

    static TicketSummary from(Ticket ticket, ZoneId zone) {
        return new TicketSummary(ticket.getId(), ticket.getEmployeeEmail(), ticket.getCategory().getId(),
                ticket.getSubject(), ticket.getPriority(), ticket.getStatus(), ticket.getAssignedAgentId(),
                ticket.getCreatedAt().atZone(zone).toOffsetDateTime(),
                ticket.getResolutionDueAt().atZone(zone).toOffsetDateTime());
    }
}
