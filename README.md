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

## API

| Method | Path | What |
|---|---|---|
| POST | `/api/categories` | Create a category (`name`, `active`, default true) |
| PUT | `/api/categories/{id}` | Rename or (de)activate a category |
| GET | `/api/categories/{id}` | Get a category |
| POST | `/api/agents` | Create an agent (`name`, `active` default true, `maxActiveTickets` 1–50 default 5) |
| PUT | `/api/agents/{id}` | Rename, (de)activate or change capacity; capacity below the tickets in progress → 409 |
| GET | `/api/agents/{id}` | Get an agent with `activeTickets` (tickets in progress) |
| POST | `/api/tickets` | Raise a ticket (`employeeName`, `employeeEmail`, `categoryId`, `subject`, `description`, `priority` LOW/MEDIUM/HIGH); server sets `status` OPEN, `createdAt` and `resolutionDueAt` (+24/8/2 h) |
| GET | `/api/tickets/{id}` | Get a ticket with its status and deadline |
| POST | `/api/tickets/{id}/assign` | Assign an OPEN ticket to an active agent (`agentId`) → IN_PROGRESS; at capacity or already assigned → 409 |
| POST | `/api/tickets/{id}/resolve` | Resolve an IN_PROGRESS ticket (`resolutionNote`); server records `resolvedAt` and the agent's capacity is freed. Same note again → 200 unchanged; different note → 409 |
| GET | `/api/reports/sla?date=YYYY-MM-DD` | For an IST calendar date of resolution: resolved, within-target and late counts per priority, totals, and average resolution time in whole minutes |
| GET | `/api/tickets?status=&priority=&categoryId=&assignedAgentId=&employeeEmail=&size=&cursor=` | Search tickets, highest priority first, then oldest, then id; pass `nextCursor` back as `cursor` for the next page (`size` 1–100, default 20) |

```bash
curl -X POST localhost:8080/api/categories -H 'Content-Type: application/json' -d '{"name":"Hardware"}'
curl -X POST localhost:8080/api/tickets -H 'Content-Type: application/json' \
  -d '{"employeeName":"Asha","employeeEmail":"asha@example.com","categoryId":1,"subject":"Laptop","description":"No boot","priority":"HIGH"}'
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
| 1 | Support Tickets and Agents API | [#1](../../pull/1) |
| 2 | Ticket Search | [#2](../../pull/2) |
| 3 | Concurrent Agent Assignment | [#3](../../pull/3) |
| 4 | Resolution and SLA Report | [#4](../../pull/4) |
