package in.tdb.support.report;

import com.fasterxml.jackson.databind.JsonNode;
import in.tdb.support.support.IntegrationTest;
import java.time.OffsetDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class SlaReportTest extends IntegrationTest {

    @Test
    void ticketResolvedAtItsDeadlineIsWithinTargetAndOneMinuteLaterIsLate() {
        resolvedTicket("HIGH", "2027-02-10T10:00:00+05:30", "2027-02-10T12:00:00+05:30");
        resolvedTicket("HIGH", "2027-02-10T10:00:00+05:30", "2027-02-10T12:01:00+05:30");

        JsonNode report = report("2027-02-10");

        assertThat(row(report, "HIGH")).isEqualTo(Map.of("resolved", 2L, "withinTarget", 1L, "late", 1L));
    }

    @Test
    void ticketResolvedAtQuarterPastMidnightIstAppearsOnThatIstDate() {
        resolvedTicket("LOW", "2027-03-09T23:00:00+05:30", "2027-03-10T00:15:00+05:30");

        assertThat(report("2027-03-10").get("totalResolved").asLong()).isEqualTo(1);
        assertThat(report("2027-03-09").get("totalResolved").asLong()).isZero();
    }

    @Test
    void resolutionAtExactlyMidnightIstBelongsOnlyToTheNewDay() {
        resolvedTicket("LOW", "2027-06-10T20:00:00+05:30", "2027-06-10T23:59:59.999999+05:30");
        resolvedTicket("LOW", "2027-06-10T20:00:00+05:30", "2027-06-11T00:00:00+05:30");

        assertThat(report("2027-06-10").get("totalResolved").asLong()).isEqualTo(1);
        assertThat(report("2027-06-11").get("totalResolved").asLong()).isEqualTo(1);
    }

    @Test
    void totalsReconcileWithPriorityBreakdownAndAverageIsWholeMinutes() {
        resolvedTicket("HIGH", "2027-04-01T09:00:00+05:30", "2027-04-01T10:00:00+05:30");
        resolvedTicket("HIGH", "2027-04-01T09:00:00+05:30", "2027-04-01T11:30:00+05:30");
        resolvedTicket("MEDIUM", "2027-04-01T08:00:00+05:30", "2027-04-01T10:00:30+05:30");
        resolvedTicket("LOW", "2027-03-31T09:00:00+05:30", "2027-04-01T10:00:00+05:30");
        resolvedTicket("MEDIUM", "2027-04-02T08:00:00+05:30", "2027-04-02T09:00:00+05:30");

        JsonNode report = report("2027-04-01");

        assertThat(row(report, "HIGH")).isEqualTo(Map.of("resolved", 2L, "withinTarget", 1L, "late", 1L));
        assertThat(row(report, "MEDIUM")).isEqualTo(Map.of("resolved", 1L, "withinTarget", 1L, "late", 0L));
        assertThat(row(report, "LOW")).isEqualTo(Map.of("resolved", 1L, "withinTarget", 0L, "late", 1L));
        assertThat(report.get("totalResolved").asLong()).isEqualTo(4);
        assertThat(report.get("totalWithinTarget").asLong()).isEqualTo(2);
        assertThat(report.get("totalLate").asLong()).isEqualTo(2);
        long sumOfRows = 0;
        for (JsonNode r : report.get("byPriority")) {
            sumOfRows += r.get("resolved").asLong();
            assertThat(r.get("withinTarget").asLong() + r.get("late").asLong()).isEqualTo(r.get("resolved").asLong());
        }
        assertThat(sumOfRows).isEqualTo(report.get("totalResolved").asLong());
        assertThat(report.get("averageResolutionMinutes").asLong()).isEqualTo(457);
    }

    @Test
    void dayWithoutResolutionsReportsZerosForEveryPriority() {
        JsonNode report = report("2027-05-20");

        assertThat(report.get("byPriority")).hasSize(3);
        assertThat(report.get("byPriority").findValuesAsText("priority")).containsExactly("HIGH", "MEDIUM", "LOW");
        assertThat(report.get("totalResolved").asLong()).isZero();
        assertThat(report.get("averageResolutionMinutes").isNull()).isTrue();
    }

    @Test
    void missingOrMalformedDateIsRejected() {
        assertStatus(get("/api/reports/sla"), HttpStatus.BAD_REQUEST);
        assertStatus(get("/api/reports/sla?date=10-03-2027"), HttpStatus.BAD_REQUEST);
    }

    private void resolvedTicket(String priority, String createdAt, String resolvedAt) {
        clock.set(OffsetDateTime.parse(createdAt).toInstant());
        long ticketId = createTicketId(createCategory(true), priority);
        long agentId = createAgent(true);
        assertStatus(post("/api/tickets/" + ticketId + "/assign", Map.of("agentId", agentId)), HttpStatus.OK);
        clock.set(OffsetDateTime.parse(resolvedAt).toInstant());
        assertStatus(post("/api/tickets/" + ticketId + "/resolve", Map.of("resolutionNote", "Done")), HttpStatus.OK);
    }

    private JsonNode report(String date) {
        ResponseEntity<JsonNode> response = get("/api/reports/sla?date=" + date);
        assertStatus(response, HttpStatus.OK);
        return response.getBody();
    }

    private static Map<String, Long> row(JsonNode report, String priority) {
        for (JsonNode r : report.get("byPriority")) {
            if (r.get("priority").asText().equals(priority)) {
                return Map.of("resolved", r.get("resolved").asLong(), "withinTarget", r.get("withinTarget").asLong(),
                        "late", r.get("late").asLong());
            }
        }
        throw new AssertionError("no row for " + priority + " in " + report);
    }
}
