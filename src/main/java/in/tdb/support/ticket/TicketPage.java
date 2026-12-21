package in.tdb.support.ticket;

import java.util.List;

public record TicketPage(List<TicketSummary> items, String nextCursor) {
}
