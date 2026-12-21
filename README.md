# support-ticket-backend

Backend for an internal IT support desk: employees raise tickets, supervisors assign them to agents within each agent's capacity, and the team tracks resolution times against priority-based targets.

Spring Boot 3.4.0 · Java 21 · H2 (in-memory, PostgreSQL mode) · Flyway

## Run

```bash
mvn spring-boot:run          # http://localhost:8080
```

## Test

```bash
mvn test
```

## Error format

Every error response has the same JSON shape:

```json
{ "timestamp": "...", "status": 400, "code": "VALIDATION_FAILED", "message": "...", "path": "/...",
  "fieldErrors": [ { "field": "phone", "message": "must be 10 digits" } ] }
```

## Pull requests

| # | Problem | PR |
|---|---------|----|
| 1 | Support Tickets and Agents API | |
| 2 | Ticket Search | |
| 3 | Concurrent Agent Assignment | |
| 4 | Resolution and SLA Report | |
