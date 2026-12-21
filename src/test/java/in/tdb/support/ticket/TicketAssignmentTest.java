package in.tdb.support.ticket;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.support.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class TicketAssignmentTest extends IntegrationTest {

    @Test
    void agentWithCapacityThreeAndTwoAssignedAcceptsOneMoreButNotAFourth() {
        long categoryId = createCategory(true);
        long agentId = createAgentWithCapacity(3);
        assertStatus(assign(createTicketId(categoryId, "LOW"), agentId), HttpStatus.OK);
        assertStatus(assign(createTicketId(categoryId, "LOW"), agentId), HttpStatus.OK);

        ResponseEntity<JsonNode> third = assign(createTicketId(categoryId, "HIGH"), agentId);
        long fourthTicket = createTicketId(categoryId, "HIGH");
        ResponseEntity<JsonNode> fourth = assign(fourthTicket, agentId);

        assertStatus(third, HttpStatus.OK);
        assertThat(third.getBody().get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(third.getBody().get("assignedAgentId").asLong()).isEqualTo(agentId);
        assertStatus(fourth, HttpStatus.CONFLICT);
        assertThat(fourth.getBody().get("code").asText()).isEqualTo("AGENT_AT_CAPACITY");
        assertThat(get("/api/tickets/" + fourthTicket).getBody().get("status").asText()).isEqualTo("OPEN");
        assertThat(get("/api/agents/" + agentId).getBody().get("activeTickets").asLong()).isEqualTo(3);
    }

    @Test
    void twentyConcurrentAssignmentsToAgentWithCapacityFiveSucceedExactlyFive() throws Exception {
        long categoryId = createCategory(true);
        long agentId = createAgentWithCapacity(5);
        List<Long> ticketIds = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            ticketIds.add(createTicketId(categoryId, "MEDIUM"));
        }

        List<ResponseEntity<JsonNode>> responses = simultaneously(20, i -> assign(ticketIds.get(i), agentId));

        List<ResponseEntity<JsonNode>> accepted = responses.stream()
                .filter(r -> r.getStatusCode() == HttpStatus.OK).toList();
        List<ResponseEntity<JsonNode>> rejected = responses.stream()
                .filter(r -> r.getStatusCode() != HttpStatus.OK).toList();
        assertThat(accepted).hasSize(5);
        assertThat(rejected).hasSize(15).allSatisfy(r -> {
            assertStatus(r, HttpStatus.CONFLICT);
            assertThat(r.getBody().get("code").asText()).isEqualTo("AGENT_AT_CAPACITY");
        });
        assertThat(jdbc.queryForObject("select count(*) from ticket where assigned_agent_id = ? and status = 'IN_PROGRESS'",
                Integer.class, agentId)).isEqualTo(5);
        assertThat(jdbc.queryForObject("select count(*) from ticket where category_id = ? and status = 'OPEN' "
                + "and assigned_agent_id is null", Integer.class, categoryId)).isEqualTo(15);
    }

    @Test
    void oneTicketAssignedConcurrentlyToTenAgentsGoesToExactlyOne() throws Exception {
        long ticketId = createTicketId(createCategory(true), "HIGH");
        List<Long> agentIds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            agentIds.add(createAgentWithCapacity(5));
        }

        List<ResponseEntity<JsonNode>> responses = simultaneously(10, i -> assign(ticketId, agentIds.get(i)));

        assertThat(responses.stream().filter(r -> r.getStatusCode() == HttpStatus.OK)).hasSize(1);
        assertThat(responses.stream().filter(r -> r.getStatusCode() != HttpStatus.OK)).hasSize(9)
                .allSatisfy(r -> assertThat(r.getBody().get("code").asText()).as("%s", r.getBody())
                        .isEqualTo("TICKET_ALREADY_ASSIGNED"));
        long winner = get("/api/tickets/" + ticketId).getBody().get("assignedAgentId").asLong();
        assertThat(agentIds).contains(winner);
        assertThat(jdbc.queryForObject("select count(*) from ticket where id = ? and status = 'IN_PROGRESS'",
                Integer.class, ticketId)).isEqualTo(1);
    }

    @Test
    void alreadyAssignedTicketIsRejectedAndKeepsItsAgent() {
        long ticketId = createTicketId(createCategory(true), "LOW");
        long first = createAgentWithCapacity(2);
        long second = createAgentWithCapacity(2);
        assertStatus(assign(ticketId, first), HttpStatus.OK);

        ResponseEntity<JsonNode> again = assign(ticketId, second);

        assertStatus(again, HttpStatus.CONFLICT);
        assertThat(again.getBody().get("code").asText()).isEqualTo("TICKET_ALREADY_ASSIGNED");
        assertThat(get("/api/tickets/" + ticketId).getBody().get("assignedAgentId").asLong()).isEqualTo(first);
        assertThat(get("/api/agents/" + second).getBody().get("activeTickets").asLong()).isZero();
    }

    @Test
    void retryingTheSameAssignmentSucceedsWithoutUsingMoreCapacity() {
        long categoryId = createCategory(true);
        long agentId = createAgentWithCapacity(1);
        long ticketId = createTicketId(categoryId, "HIGH");
        assertStatus(assign(ticketId, agentId), HttpStatus.OK);

        ResponseEntity<JsonNode> retry = assign(ticketId, agentId);

        assertStatus(retry, HttpStatus.OK);
        assertThat(retry.getBody().get("assignedAgentId").asLong()).isEqualTo(agentId);
        assertThat(get("/api/agents/" + agentId).getBody().get("activeTickets").asLong()).isEqualTo(1);
        assertThat(assign(createTicketId(categoryId, "LOW"), agentId).getBody().get("code").asText())
                .isEqualTo("AGENT_AT_CAPACITY");
    }

    @Test
    void inactiveUnknownAgentsAndUnknownTicketsAreRejected() {
        long ticketId = createTicketId(createCategory(true), "LOW");

        ResponseEntity<JsonNode> inactive = assign(ticketId, createAgent(false));
        ResponseEntity<JsonNode> unknownAgent = assign(ticketId, 999_999L);
        ResponseEntity<JsonNode> unknownTicket = assign(999_999L, createAgentWithCapacity(1));
        ResponseEntity<JsonNode> missingAgent = post("/api/tickets/" + ticketId + "/assign", Map.of());

        assertThat(inactive.getBody().get("code").asText()).isEqualTo("AGENT_INACTIVE");
        assertStatus(inactive, HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(unknownAgent.getBody().get("code").asText()).isEqualTo("AGENT_NOT_FOUND");
        assertStatus(unknownTicket, HttpStatus.NOT_FOUND);
        assertStatus(missingAgent, HttpStatus.BAD_REQUEST);
        assertThat(get("/api/tickets/" + ticketId).getBody().get("status").asText()).isEqualTo("OPEN");
    }

    @Test
    void capacityCannotBeLoweredBelowTicketsInProgress() {
        long categoryId = createCategory(true);
        long agentId = createAgentWithCapacity(3);
        assign(createTicketId(categoryId, "LOW"), agentId);
        assign(createTicketId(categoryId, "LOW"), agentId);

        ResponseEntity<JsonNode> belowLoad = put("/api/agents/" + agentId,
                Map.of("name", "Agent", "maxActiveTickets", 1));
        ResponseEntity<JsonNode> atLoad = put("/api/agents/" + agentId, Map.of("name", "Agent", "maxActiveTickets", 2));

        assertStatus(belowLoad, HttpStatus.CONFLICT);
        assertThat(belowLoad.getBody().get("code").asText()).isEqualTo("CAPACITY_BELOW_CURRENT_LOAD");
        assertStatus(atLoad, HttpStatus.OK);
        assertThat(atLoad.getBody().get("maxActiveTickets").asInt()).isEqualTo(2);
        assertThat(assign(createTicketId(categoryId, "LOW"), agentId).getBody().get("code").asText())
                .isEqualTo("AGENT_AT_CAPACITY");
    }

    @Test
    void updateWithoutCapacityKeepsTheCurrentCapacity() {
        long agentId = createAgentWithCapacity(7);

        ResponseEntity<JsonNode> renamed = put("/api/agents/" + agentId, Map.of("name", "Renamed"));

        assertThat(renamed.getBody().get("maxActiveTickets").asInt()).isEqualTo(7);
    }

    private long createAgentWithCapacity(int maxActiveTickets) {
        ResponseEntity<JsonNode> response = post("/api/agents",
                Map.of("name", uniqueName("Agent"), "maxActiveTickets", maxActiveTickets));
        assertStatus(response, HttpStatus.CREATED);
        return response.getBody().get("id").asLong();
    }

    private ResponseEntity<JsonNode> assign(long ticketId, long agentId) {
        return post("/api/tickets/" + ticketId + "/assign", Map.of("agentId", agentId));
    }
}
