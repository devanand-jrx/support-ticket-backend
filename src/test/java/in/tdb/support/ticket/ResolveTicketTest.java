package in.tdb.support.ticket;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.support.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class ResolveTicketTest extends IntegrationTest {

    @Test
    void resolvingRecordsServerTimeAndNote() {
        long ticketId = inProgressTicket(createAgentWithCapacity(2));
        clock.set(NOW.plusMinutes(45).toInstant());

        ResponseEntity<JsonNode> resolved = resolve(ticketId, "  Reinstalled the driver ");

        assertStatus(resolved, HttpStatus.OK);
        assertThat(resolved.getBody().get("status").asText()).isEqualTo("RESOLVED");
        assertThat(resolved.getBody().get("resolvedAt").asText()).isEqualTo("2027-01-05T10:45:00+05:30");
        assertThat(resolved.getBody().get("resolutionNote").asText()).isEqualTo("Reinstalled the driver");
    }

    @Test
    void resolvedTicketNoLongerConsumesAgentCapacity() {
        long agentId = createAgentWithCapacity(1);
        long ticketId = inProgressTicket(agentId);
        long next = createTicketId(createCategory(true), "LOW");
        assertThat(assign(next, agentId).getBody().get("code").asText()).isEqualTo("AGENT_AT_CAPACITY");

        assertStatus(resolve(ticketId, "Fixed"), HttpStatus.OK);

        assertThat(get("/api/agents/" + agentId).getBody().get("activeTickets").asLong()).isZero();
        assertStatus(assign(next, agentId), HttpStatus.OK);
    }

    @Test
    void duplicateResolutionDoesNotChangeTheTimestamp() {
        long ticketId = inProgressTicket(createAgentWithCapacity(2));
        assertStatus(resolve(ticketId, "Fixed"), HttpStatus.OK);
        clock.set(NOW.plusHours(3).toInstant());

        ResponseEntity<JsonNode> retry = resolve(ticketId, "Fixed");
        ResponseEntity<JsonNode> different = resolve(ticketId, "Fixed again");

        assertStatus(retry, HttpStatus.OK);
        assertThat(retry.getBody().get("resolvedAt").asText()).isEqualTo("2027-01-05T10:00:00+05:30");
        assertStatus(different, HttpStatus.CONFLICT);
        assertThat(different.getBody().get("code").asText()).isEqualTo("TICKET_ALREADY_RESOLVED");
        JsonNode stored = get("/api/tickets/" + ticketId).getBody();
        assertThat(stored.get("resolvedAt").asText()).isEqualTo("2027-01-05T10:00:00+05:30");
        assertThat(stored.get("resolutionNote").asText()).isEqualTo("Fixed");
    }

    @Test
    void concurrentResolutionsWithDifferentNotesHaveOneWinner() throws Exception {
        long ticketId = inProgressTicket(createAgentWithCapacity(2));

        List<ResponseEntity<JsonNode>> responses = simultaneously(10, i -> resolve(ticketId, "Note " + i));

        assertThat(responses.stream().filter(r -> r.getStatusCode() == HttpStatus.OK)).hasSize(1);
        assertThat(responses.stream().filter(r -> r.getStatusCode() != HttpStatus.OK)).hasSize(9)
                .allSatisfy(r -> assertThat(r.getBody().get("code").asText()).as("%s", r.getBody())
                        .isEqualTo("TICKET_ALREADY_RESOLVED"));
    }

    @Test
    void onlyInProgressTicketsCanBeResolved() {
        long openTicket = createTicketId(createCategory(true), "LOW");

        ResponseEntity<JsonNode> open = resolve(openTicket, "Fixed");
        ResponseEntity<JsonNode> unknown = resolve(999_999L, "Fixed");
        ResponseEntity<JsonNode> blank = resolve(openTicket, "  ");

        assertStatus(open, HttpStatus.CONFLICT);
        assertThat(open.getBody().get("code").asText()).isEqualTo("TICKET_NOT_IN_PROGRESS");
        assertStatus(unknown, HttpStatus.NOT_FOUND);
        assertStatus(blank, HttpStatus.BAD_REQUEST);
        assertThat(get("/api/tickets/" + openTicket).getBody().get("status").asText()).isEqualTo("OPEN");
    }

    private long createAgentWithCapacity(int maxActiveTickets) {
        ResponseEntity<JsonNode> response = post("/api/agents",
                Map.of("name", uniqueName("Agent"), "maxActiveTickets", maxActiveTickets));
        assertStatus(response, HttpStatus.CREATED);
        return response.getBody().get("id").asLong();
    }

    private long inProgressTicket(long agentId) {
        long ticketId = createTicketId(createCategory(true), "HIGH");
        assertStatus(assign(ticketId, agentId), HttpStatus.OK);
        return ticketId;
    }

    private ResponseEntity<JsonNode> assign(long ticketId, long agentId) {
        return post("/api/tickets/" + ticketId + "/assign", Map.of("agentId", agentId));
    }

    private ResponseEntity<JsonNode> resolve(long ticketId, String note) {
        return post("/api/tickets/" + ticketId + "/resolve", Map.of("resolutionNote", note));
    }
}
