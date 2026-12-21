package in.tdb.support.ticket;

import java.time.OffsetDateTime;
import java.time.ZoneId;

public record TicketResponse(Long id, String employeeName, String employeeEmail, Long categoryId,
                             String categoryName, String subject, String description, Priority priority,
                             TicketStatus status, Long assignedAgentId, OffsetDateTime createdAt, OffsetDateTime resolutionDueAt,
                             OffsetDateTime resolvedAt, String resolutionNote) {

    static TicketResponse from(Ticket ticket, ZoneId zone) {
        return new TicketResponse(ticket.getId(), ticket.getEmployeeName(), ticket.getEmployeeEmail(),
                ticket.getCategory().getId(), ticket.getCategory().getName(), ticket.getSubject(),
                ticket.getDescription(), ticket.getPriority(), ticket.getStatus(), ticket.getAssignedAgentId(),
                ticket.getCreatedAt().atZone(zone).toOffsetDateTime(),
                ticket.getResolutionDueAt().atZone(zone).toOffsetDateTime(),
                ticket.getResolvedAt() == null ? null : ticket.getResolvedAt().atZone(zone).toOffsetDateTime(),
                ticket.getResolutionNote());
    }
}
