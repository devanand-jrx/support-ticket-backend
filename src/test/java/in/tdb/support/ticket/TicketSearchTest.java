package in.tdb.support.ticket;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.support.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketSearchTest extends IntegrationTest {

    @Test
    void filteringHighPriorityAndOpenStatusReturnsOnlyTicketsMatchingBoth() {
        long categoryId = createCategory(true);
        long highOpen = createTicketId(categoryId, "HIGH");
        long highInProgress = createTicketId(categoryId, "HIGH");
        long lowOpen = createTicketId(categoryId, "LOW");
        jdbc.update("update ticket set status = 'IN_PROGRESS' where id = ?", highInProgress);

        List<JsonNode> found = allPages("/api/tickets?priority=HIGH&status=OPEN&size=50");

        assertThat(found).allSatisfy(t -> {
            assertThat(t.get("priority").asText()).isEqualTo("HIGH");
            assertThat(t.get("status").asText()).isEqualTo("OPEN");
        });
        assertThat(ids(found)).contains(highOpen).doesNotContain(highInProgress, lowOpen);
    }

    @Test
    void consecutivePagesHaveNoDuplicateOrOmittedTicketsInPriorityThenAgeThenIdOrder() {
        long categoryId = createCategory(true);
        long highA = createTicketId(categoryId, "HIGH");
        long low = createTicketId(categoryId, "LOW");
        long highB = createTicketId(categoryId, "HIGH");
        long highC = createTicketId(categoryId, "HIGH");
        long medium = createTicketId(categoryId, "MEDIUM");
        clock.set(NOW.plusMinutes(5).toInstant());
        long highLater = createTicketId(categoryId, "HIGH");
        long mediumLater = createTicketId(categoryId, "MEDIUM");
        String firstPage = "/api/tickets?categoryId=" + categoryId + "&size=2";

        List<List<Long>> pages = new ArrayList<>();
        String url = firstPage;
        while (url != null) {
            ResponseEntity<JsonNode> page = get(url);
            assertStatus(page, HttpStatus.OK);
            pages.add(ids(page.getBody().get("items")));
            JsonNode next = page.getBody().get("nextCursor");
            url = next.isNull() ? null : firstPage + "&cursor=" + next.asText();
        }

        assertThat(pages).containsExactly(
                List.of(highA, highB),
                List.of(highC, highLater),
                List.of(medium, mediumLater),
                List.of(low));
    }

    @Test
    void exactEmailSearchIgnoresCaseAndSurroundingSpaces() {
        long categoryId = createCategory(true);
        String email = uniqueName("meera").toLowerCase() + "@example.com";
        ResponseEntity<JsonNode> mine = post("/api/tickets", ticketBody(categoryId, "LOW", email));
        createTicketId(categoryId, "LOW");

        ResponseEntity<JsonNode> found = http.getForEntity("/api/tickets?employeeEmail={email}", JsonNode.class,
                "  " + email.toUpperCase() + " ");

        assertStatus(found, HttpStatus.OK);
        assertThat(ids(found.getBody().get("items"))).containsExactly(mine.getBody().get("id").asLong());
    }

    @Test
    void filtersByCategoryAndAssignedAgent() {
        long categoryId = createCategory(true);
        long agentId = createAgent(true);
        long assigned = createTicketId(categoryId, "MEDIUM");
        long unassigned = createTicketId(categoryId, "MEDIUM");
        jdbc.update("update ticket set assigned_agent_id = ?, status = 'IN_PROGRESS' where id = ?", agentId, assigned);

        List<JsonNode> byAgent = allPages("/api/tickets?assignedAgentId=" + agentId);
        List<JsonNode> byCategory = allPages("/api/tickets?categoryId=" + categoryId);

        assertThat(ids(byAgent)).containsExactly(assigned);
        assertThat(byAgent.get(0).get("assignedAgentId").asLong()).isEqualTo(agentId);
        assertThat(ids(byCategory)).containsExactly(assigned, unassigned);
    }

    @Test
    void noMatchReturnsEmptyPageWithoutCursor() {
        ResponseEntity<JsonNode> empty = get("/api/tickets?categoryId=" + createCategory(true));

        assertStatus(empty, HttpStatus.OK);
        assertThat(empty.getBody().get("items")).isEmpty();
        assertThat(empty.getBody().get("nextCursor").isNull()).isTrue();
    }

    @Test
    void invalidParametersAreRejected() {
        ResponseEntity<JsonNode> badCursor = get("/api/tickets?cursor=not-a-cursor");
        ResponseEntity<JsonNode> badSize = get("/api/tickets?size=0");
        ResponseEntity<JsonNode> badStatus = get("/api/tickets?status=CLOSED");

        assertStatus(badCursor, HttpStatus.BAD_REQUEST);
        assertThat(badCursor.getBody().get("code").asText()).isEqualTo("INVALID_CURSOR");
        assertStatus(badSize, HttpStatus.BAD_REQUEST);
        assertThat(badSize.getBody().get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertStatus(badStatus, HttpStatus.BAD_REQUEST);
        assertThat(badStatus.getBody().get("code").asText()).isEqualTo("MALFORMED_REQUEST");
    }

    @Test
    void databaseRejectsAPriorityChangeThatLeavesTheRankBehind() {
        long id = createTicketId(createCategory(true), "LOW");

        assertThatThrownBy(() -> jdbc.update("update ticket set priority = 'HIGH' where id = ?", id))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_ticket_priority_rank");
        assertThat(jdbc.queryForObject("select priority_rank from ticket where id = ?", Integer.class, id))
                .isEqualTo(1);
    }

    private List<JsonNode> allPages(String firstPage) {
        List<JsonNode> all = new ArrayList<>();
        String url = firstPage;
        while (url != null) {
            ResponseEntity<JsonNode> page = get(url);
            assertStatus(page, HttpStatus.OK);
            page.getBody().get("items").forEach(all::add);
            JsonNode next = page.getBody().get("nextCursor");
            url = next.isNull() ? null : firstPage + (firstPage.contains("?") ? "&" : "?") + "cursor=" + next.asText();
        }
        return all;
    }

    private static List<Long> ids(Iterable<JsonNode> tickets) {
        List<Long> ids = new ArrayList<>();
        tickets.forEach(t -> ids.add(t.get("id").asLong()));
        return ids;
    }
}
