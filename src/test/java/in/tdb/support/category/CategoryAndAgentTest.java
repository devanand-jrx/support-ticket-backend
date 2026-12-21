package in.tdb.support.category;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.support.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryAndAgentTest extends IntegrationTest {

    @Test
    void deactivatedCategoryStopsAcceptingTickets() {
        long categoryId = createCategory(true);
        String name = get("/api/categories/" + categoryId).getBody().get("name").asText();

        ResponseEntity<JsonNode> updated = put("/api/categories/" + categoryId, Map.of("name", name, "active", false));

        assertStatus(updated, HttpStatus.OK);
        assertThat(updated.getBody().get("active").asBoolean()).isFalse();
        assertThat(createTicket(categoryId, "LOW").getBody().get("code").asText()).isEqualTo("CATEGORY_INACTIVE");
    }

    @Test
    void duplicateCategoryNameIsRejected() {
        String name = uniqueName("Network");
        assertStatus(post("/api/categories", Map.of("name", name)), HttpStatus.CREATED);

        ResponseEntity<JsonNode> duplicate = post("/api/categories", Map.of("name", " " + name + " "));

        assertStatus(duplicate, HttpStatus.CONFLICT);
        assertThat(duplicate.getBody().get("code").asText()).isEqualTo("CATEGORY_NAME_TAKEN");
    }

    @Test
    void agentIsActiveByDefaultAndCanBeDeactivated() {
        ResponseEntity<JsonNode> created = post("/api/agents", Map.of("name", "Ravi"));
        long id = created.getBody().get("id").asLong();

        ResponseEntity<JsonNode> updated = put("/api/agents/" + id, Map.of("name", "Ravi K", "active", false));

        assertStatus(created, HttpStatus.CREATED);
        assertThat(created.getBody().get("active").asBoolean()).isTrue();
        assertThat(updated.getBody().get("name").asText()).isEqualTo("Ravi K");
        assertThat(get("/api/agents/" + id).getBody().get("active").asBoolean()).isFalse();
    }

    @Test
    void blankAgentNameIsRejected() {
        ResponseEntity<JsonNode> rejected = post("/api/agents", Map.of("name", ""));

        assertStatus(rejected, HttpStatus.BAD_REQUEST);
        assertThat(rejected.getBody().get("fieldErrors").get(0).get("field").asText()).isEqualTo("name");
    }
}
