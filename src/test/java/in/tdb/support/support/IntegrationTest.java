package in.tdb.support.support;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(IntegrationTest.ClockConfig.class)
public abstract class IntegrationTest {

    protected static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    protected static final OffsetDateTime NOW = OffsetDateTime.parse("2027-01-05T10:00:00+05:30");

    private static final AtomicInteger NAMES = new AtomicInteger();

    @Autowired
    protected TestRestTemplate http;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected JdbcTemplate jdbc;

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW.toInstant(), IST);
        }
    }

    @BeforeEach
    void resetClock() {
        clock.set(NOW.toInstant());
    }

    protected ResponseEntity<JsonNode> post(String path, Object body) {
        return http.postForEntity(path, body, JsonNode.class);
    }

    protected ResponseEntity<JsonNode> put(String path, Object body) {
        return http.exchange(path, HttpMethod.PUT, new HttpEntity<>(body), JsonNode.class);
    }

    protected ResponseEntity<JsonNode> get(String path) {
        return http.exchange(path, HttpMethod.GET, null, JsonNode.class);
    }

    protected static String uniqueName(String prefix) {
        return prefix + "-" + NAMES.incrementAndGet();
    }

    protected static void assertStatus(ResponseEntity<JsonNode> response, HttpStatus expected) {
        assertThat(response.getStatusCode()).as("%s", response.getBody()).isEqualTo(expected);
    }

    protected long createCategory(boolean active) {
        ResponseEntity<JsonNode> response = post("/api/categories",
                Map.of("name", uniqueName("Category"), "active", active));
        assertStatus(response, HttpStatus.CREATED);
        return response.getBody().get("id").asLong();
    }

    protected long createAgent(boolean active) {
        ResponseEntity<JsonNode> response = post("/api/agents", Map.of("name", uniqueName("Agent"), "active", active));
        assertStatus(response, HttpStatus.CREATED);
        return response.getBody().get("id").asLong();
    }

    protected static Map<String, Object> ticketBody(long categoryId, String priority, String email) {
        Map<String, Object> body = new HashMap<>();
        body.put("employeeName", "Asha Menon");
        body.put("employeeEmail", email);
        body.put("categoryId", categoryId);
        body.put("subject", "Laptop will not boot");
        body.put("description", "Black screen after the latest update");
        body.put("priority", priority);
        return body;
    }

    protected ResponseEntity<JsonNode> createTicket(long categoryId, String priority) {
        return post("/api/tickets", ticketBody(categoryId, priority, "asha@example.com"));
    }

    protected long createTicketId(long categoryId, String priority) {
        ResponseEntity<JsonNode> response = createTicket(categoryId, priority);
        assertStatus(response, HttpStatus.CREATED);
        return response.getBody().get("id").asLong();
    }

    protected List<ResponseEntity<JsonNode>> simultaneously(int requests, IntFunction<ResponseEntity<JsonNode>> call)
            throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(requests);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<ResponseEntity<JsonNode>>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                int n = i;
                futures.add(pool.submit(() -> {
                    start.await();
                    return call.apply(n);
                }));
            }
            start.countDown();
            List<ResponseEntity<JsonNode>> responses = new ArrayList<>();
            for (Future<ResponseEntity<JsonNode>> f : futures) {
                responses.add(f.get(30, TimeUnit.SECONDS));
            }
            return responses;
        } finally {
            pool.shutdownNow();
        }
    }
}
