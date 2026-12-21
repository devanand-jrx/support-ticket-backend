package in.tdb.support.ticket;

public record TicketSearch(TicketStatus status, Priority priority, Long categoryId, Long assignedAgentId,
                           String employeeEmail, int size, TicketCursor after) {
}
