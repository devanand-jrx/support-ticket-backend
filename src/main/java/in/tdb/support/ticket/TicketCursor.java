package in.tdb.support.ticket;

import in.tdb.support.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

public record TicketCursor(int priorityRank, Instant createdAt, long id) {

    private static final String SEPARATOR = "|";

    static TicketCursor of(Ticket ticket) {
        return new TicketCursor(ticket.getPriorityRank(), ticket.getCreatedAt(), ticket.getId());
    }

    String encode() {
        String raw = priorityRank + SEPARATOR + createdAt + SEPARATOR + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    static TicketCursor decode(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            String raw = new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8);
            String[] parts = raw.split("\\|", -1);
            return new TicketCursor(Integer.parseInt(parts[0]), Instant.parse(parts[1]), Long.parseLong(parts[2]));
        } catch (RuntimeException e) {
            throw ApiException.badRequest("INVALID_CURSOR", "cursor is not a value returned as nextCursor");
        }
    }
}
