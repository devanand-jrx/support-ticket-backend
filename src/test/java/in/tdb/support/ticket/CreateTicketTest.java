package in.tdb.support.ticket;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.support.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class CreateTicketTest extends IntegrationTest {

    @Test
    void highPriorityTicketCreatedAtTenIstIsDueAtNoonIstSameDay() {
        long categoryId = createCategory(true);

        ResponseEntity<JsonNode> created = createTicket(categoryId, "HIGH");

        assertStatus(created, HttpStatus.CREATED);
        assertThat(created.getBody().get("createdAt").asText()).isEqualTo("2027-01-05T10:00:00+05:30");
        assertThat(created.getBody().get("resolutionDueAt").asText()).isEqualTo("2027-01-05T12:00:00+05:30");
        assertThat(created.getBody().get("status").asText()).isEqualTo("OPEN");
    }

    @Test
    void mediumAndLowTicketsGetEightAndTwentyFourHourTargets() {
        long categoryId = createCategory(true);

        assertThat(createTicket(categoryId, "MEDIUM").getBody().get("resolutionDueAt").asText())
                .isEqualTo("2027-01-05T18:00:00+05:30");
        assertThat(createTicket(categoryId, "LOW").getBody().get("resolutionDueAt").asText())
                .isEqualTo("2027-01-06T10:00:00+05:30");
    }

    @Test
    void ticketInInactiveCategoryIsRejectedAndNotSaved() {
        long categoryId = createCategory(false);
        Integer before = jdbc.queryForObject("select count(*) from ticket", Integer.class);

        ResponseEntity<JsonNode> rejected = createTicket(categoryId, "LOW");

        assertStatus(rejected, HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(rejected.getBody().get("code").asText()).isEqualTo("CATEGORY_INACTIVE");
        assertThat(jdbc.queryForObject("select count(*) from ticket", Integer.class)).isEqualTo(before);
    }

    @Test
    void unknownCategoryIsRejected() {
        ResponseEntity<JsonNode> rejected = createTicket(999_999L, "LOW");

        assertStatus(rejected, HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(rejected.getBody().get("code").asText()).isEqualTo("CATEGORY_NOT_FOUND");
    }

    @Test
    void invalidFieldsAreRejectedWithFieldErrors() {
        Map<String, Object> body = ticketBody(createCategory(true), "LOW", "not-an-email");
        body.put("subject", " ");

        ResponseEntity<JsonNode> rejected = post("/api/tickets", body);

        assertStatus(rejected, HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(rejected.getBody().get("fieldErrors").findValuesAsText("field"))
                .containsExactlyInAnyOrder("employeeEmail", "subject");
    }

    @Test
    void unknownPriorityIsRejectedAsAFieldErrorListingAllowedValues() {
        ResponseEntity<JsonNode> rejected = createTicket(createCategory(true), "URGENT");

        assertStatus(rejected, HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(rejected.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("priority");
        assertThat(rejected.getBody().get("fieldErrors").get(0).get("message").asText())
                .isEqualTo("must be one of LOW, MEDIUM, HIGH");
    }

    @Test
    void unreadableJsonIsStillMalformedRequest() {
        ResponseEntity<JsonNode> rejected = http.exchange(RequestEntity.post("/api/tickets")
                .contentType(MediaType.APPLICATION_JSON).body("{\"priority\":"), JsonNode.class);

        assertStatus(rejected, HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().get("code").asText()).isEqualTo("MALFORMED_REQUEST");
    }

    @Test
    void clientCannotChooseStatusOrCreationTime() {
        Map<String, Object> body = ticketBody(createCategory(true), "LOW", "  Asha@Example.COM ");
        body.put("status", "RESOLVED");
        body.put("createdAt", "2020-01-01T00:00:00Z");

        ResponseEntity<JsonNode> created = post("/api/tickets", body);

        assertStatus(created, HttpStatus.CREATED);
        assertThat(created.getBody().get("status").asText()).isEqualTo("OPEN");
        assertThat(created.getBody().get("createdAt").asText()).isEqualTo("2027-01-05T10:00:00+05:30");
        assertThat(created.getBody().get("employeeEmail").asText()).isEqualTo("asha@example.com");
    }

    @Test
    void getReturnsTicketDetailsAndUnknownIdIs404() {
        long categoryId = createCategory(true);
        long id = createTicketId(categoryId, "MEDIUM");

        ResponseEntity<JsonNode> found = get("/api/tickets/" + id);
        ResponseEntity<JsonNode> missing = get("/api/tickets/999999");

        assertStatus(found, HttpStatus.OK);
        assertThat(found.getBody().get("categoryId").asLong()).isEqualTo(categoryId);
        assertThat(found.getBody().get("priority").asText()).isEqualTo("MEDIUM");
        assertThat(found.getBody().get("subject").asText()).isEqualTo("Laptop will not boot");
        assertStatus(missing, HttpStatus.NOT_FOUND);
        assertThat(missing.getBody().get("code").asText()).isEqualTo("NOT_FOUND");
    }
}
