# Support Ticket Management API

A RESTful backend for centralizing customer support operations, built with Java 21, Spring Boot 3.5, Spring Data JPA,
and PostgreSQL.

## Business problem

Support requests managed through shared mailboxes and spreadsheets are difficult to prioritize, assign, track, and
audit. This API provides a single source of truth for customers, support agents, tickets, comments, and ticket lifecycle
events. It enforces ownership and assignment rules, validates ticket state transitions, and preserves an audit trail for
operational accountability.

## Features

- Customer and support-agent management with case-insensitive unique email validation.
- Ticket creation with an immutable initial `OPEN` status and a `CREATED` audit event (plus optional initial agent
  assignment).
- Ticket filtering by status, priority, customer, and assigned agent, with pageable sorting.
- Explicit status state machine and controlled reopening of resolved tickets.
- Single-agent assignment and unassignment with active-agent validation and assignment history.
- Comments with author identity validation (`CUSTOMER` or `AGENT`) and closed-ticket restrictions.
- Centralized structured API errors (`ErrorResponse`) without stack-trace disclosure.

## Ticket state transition matrix

Rows are the current state; columns are the requested next state. `✓` is allowed and `—` is rejected.

| From / To            | OPEN | IN_PROGRESS | WAITING_FOR_CUSTOMER | RESOLVED | CLOSED |
|----------------------|:----:|:-----------:|:--------------------:|:--------:|:------:|
| OPEN                 |  —   |     ✓      |          ✓          |    ✓    |   ✓   |
| IN_PROGRESS          |  ✓  |      —      |          ✓          |    ✓    |   ✓   |
| WAITING_FOR_CUSTOMER |  —   |     ✓      |          —           |    ✓    |   ✓   |
| RESOLVED             |  —   |     ✓      |          —           |    —     |   ✓   |
| CLOSED               |  —   |      —      |          —           |    —     |   —    |

A transition to the current state is invalid. `CLOSED` is terminal. `RESOLVED` can be explicitly reopened to
`IN_PROGRESS`. Closed tickets cannot be updated, reassigned, or commented on.

## Technology stack

- Java 21
- Spring Boot 3.5.16
- Spring MVC, Jakarta Bean Validation, Spring Data JPA / Hibernate
- PostgreSQL (runtime database)
- H2 (isolated integration-test database)
- Maven Wrapper, JUnit 5, Mockito, Spring Boot Test, MockMvc

## Architecture

Package root: `com.example.supportticket`.

```text
controller/     REST endpoints and request validation
dto/request/    Validated request records
dto/response/   API response records (including ErrorResponse)
entity/         JPA entities (Customer, SupportAgent, Ticket, TicketComment, TicketHistory)
enums/          Domain states, priorities, author types, and audit event types
exception/      Domain exceptions and centralized GlobalExceptionHandler
mapper/         Entity-to-DTO mapping components
repository/     Spring Data JPA repositories and Specification queries
service/        Service interfaces
service/impl/   Transactional business rules and state machine logic
```

### Data model

| Entity          | Relationship / purpose                                                                                    |
|-----------------|-----------------------------------------------------------------------------------------------------------|
| `Customer`      | Owns many tickets; customer email is unique (case-insensitive).                                           |
| `SupportAgent`  | May be assigned to many tickets; agent email is unique (case-insensitive).                                |
| `Ticket`        | Belongs to one customer and optionally one support agent. Stores priority, status, and timestamps.        |
| `TicketComment` | Belongs to one ticket and identifies a customer or agent author by type and ID.                           |
| `TicketHistory` | Belongs to one ticket and records creation, status, assignment/unassignment, priority, and update events. |

Associations from child records to parent entities use lazy many-to-one relationships. Foreign keys, unique constraints,
and indexes are defined in the entity mappings.

## Configuration

Copy the example environment file and adjust values as required:

```bash
cp .env.example .env
```

The environment variables are consumed by `application.yml` and `docker-compose.yml`:

| Variable            | Purpose                                  | Default             |
|---------------------|------------------------------------------|---------------------|
| `DB_HOST`           | PostgreSQL host for the application      | `localhost`         |
| `DB_PORT`           | PostgreSQL port                          | `5432`              |
| `DB_NAME`           | Database name                            | `support_ticket_db` |
| `DB_USERNAME`       | Database user                            | `support_user`      |
| `DB_PASSWORD`       | Database password                        | `change_me`         |
| `POSTGRES_DB`       | Container database name                  | `support_ticket_db` |
| `POSTGRES_USER`     | Container database user                  | `support_user`      |
| `POSTGRES_PASSWORD` | Container database password              | `change_me`         |
| `POSTGRES_PORT`     | Host port mapped to PostgreSQL container | `5432`              |
| `SERVER_PORT`       | HTTP server port                         | `8080`              |

Do not commit `.env`; it is excluded by `.gitignore`.

## Run locally

Requirements: JDK 21 and Docker with the Compose plugin.

```bash
cp .env.example .env
# Start PostgreSQL
docker compose up -d
# Start the API
./mvnw spring-boot:run
```

The API listens on `http://localhost:8080` by default. To stop PostgreSQL:

```bash
docker compose down
```

## REST API reference

All endpoints are prefixed with `/api/v1`. JSON enum values are case-sensitive.

| Method | Endpoint                       | Description                                             | Success |
|--------|--------------------------------|---------------------------------------------------------|---------|
| POST   | `/customers`                   | Create customer                                         | `201`   |
| GET    | `/customers`                   | List customers                                          | `200`   |
| GET    | `/customers/{id}`              | Get customer                                            | `200`   |
| PUT    | `/customers/{id}`              | Update customer                                         | `200`   |
| POST   | `/agents`                      | Create support agent                                    | `201`   |
| GET    | `/agents?active=true`          | List agents, optionally filter by active flag           | `200`   |
| GET    | `/agents/{id}`                 | Get support agent                                       | `200`   |
| PUT    | `/agents/{id}`                 | Update support agent                                    | `200`   |
| POST   | `/tickets`                     | Create ticket (starts as `OPEN`)                        | `201`   |
| GET    | `/tickets`                     | Filter and paginate tickets                             | `200`   |
| GET    | `/tickets/{id}`                | Get ticket                                              | `200`   |
| PUT    | `/tickets/{id}`                | Update title, description, and priority                 | `200`   |
| PATCH  | `/tickets/{id}/status`         | Change ticket status                                    | `200`   |
| PATCH  | `/tickets/{id}/assignment`     | Assign or unassign an agent (`agentId: null` unassigns) | `200`   |
| POST   | `/tickets/{ticketId}/comments` | Add comment                                             | `201`   |
| GET    | `/tickets/{ticketId}/comments` | List comments oldest first                              | `200`   |
| GET    | `/tickets/{ticketId}/history`  | List audit events oldest first                          | `200`   |

Ticket list query parameters: `status`, `priority`, `customerId`, `assignedAgentId`, `page` (default `0`), `size`
(default `20`, maximum `200`), and `sort` (default `createdAt,desc`). Example:
`GET /api/v1/tickets?status=OPEN&priority=HIGH&page=0&size=10&sort=createdAt,desc`.

### cURL examples

Create a customer:

```bash
curl -X POST http://localhost:8080/api/v1/customers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Jordan Lee","email":"jordan@example.com","phone":"+1-555-0100"}'
```

Example response (`201 Created`):

```json
{
  "id": 1,
  "name": "Jordan Lee",
  "email": "jordan@example.com",
  "phone": "+1-555-0100",
  "createdAt": "2026-01-01T10:00:00",
  "updatedAt": "2026-01-01T10:00:00"
}
```

Create an active agent:

```bash
curl -X POST http://localhost:8080/api/v1/agents \
  -H 'Content-Type: application/json' \
  -d '{"name":"Taylor Morgan","email":"taylor@example.com","active":true}'
```

Create a ticket (priority is optional and defaults to `MEDIUM`):

```bash
curl -X POST http://localhost:8080/api/v1/tickets \
  -H 'Content-Type: application/json' \
  -d '{"title":"Cannot sign in","description":"The password reset flow fails.","customerId":1,"priority":"HIGH"}'
```

Example response (`201 Created`):

```json
{
  "id": 1,
  "title": "Cannot sign in",
  "description": "The password reset flow fails.",
  "priority": "HIGH",
  "status": "OPEN",
  "customerId": 1,
  "customerName": "Jordan Lee",
  "assignedAgentId": null,
  "assignedAgentName": null,
  "createdAt": "2026-01-01T10:05:00",
  "updatedAt": "2026-01-01T10:05:00"
}
```

Filter and paginate tickets:

```bash
curl 'http://localhost:8080/api/v1/tickets?status=OPEN&priority=HIGH&customerId=1&page=0&size=10&sort=createdAt,desc'
```

Change status, assign, or unassign an agent:

```bash
curl -X PATCH http://localhost:8080/api/v1/tickets/1/status \
  -H 'Content-Type: application/json' -d '{"status":"IN_PROGRESS"}'

curl -X PATCH http://localhost:8080/api/v1/tickets/1/assignment \
  -H 'Content-Type: application/json' -d '{"agentId":1}'

curl -X PATCH http://localhost:8080/api/v1/tickets/1/assignment \
  -H 'Content-Type: application/json' -d '{"agentId":null}'
```

Add a customer comment and inspect the audit trail:

```bash
curl -X POST http://localhost:8080/api/v1/tickets/1/comments \
  -H 'Content-Type: application/json' \
  -d '{"content":"I can reproduce the issue.","authorType":"CUSTOMER","authorId":1}'

curl http://localhost:8080/api/v1/tickets/1/comments
curl http://localhost:8080/api/v1/tickets/1/history
```

Example structured error (`400 Bad Request`):

```json
{
  "timestamp": "2026-01-01T10:10:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/v1/customers",
  "fieldErrors": {
    "email": "must be a well-formed email address"
  }
}
```

A duplicate email returns `409 Conflict`; missing resources return `404 Not Found`; invalid transitions, invalid
assignments, and closed-ticket restrictions return `400 Bad Request`.

## Automated tests

Run all unit and Spring Boot integration tests (the `test` profile uses an in-memory H2 database):

```bash
./mvnw test
```

The test suite includes:

- `CustomerServiceTest` and `SupportAgentServiceTest`: unit tests for creation, updates, lookups, and case-insensitive
  duplicate email enforcement.
- `TicketServiceTest`: unit tests covering ticket creation (with and without initial agent assignment), status
  transition rules and reopening, agent assignment and unassignment, priority/detail updates, author validation on
  comments, and closed-ticket restrictions.
- `TicketControllerIntegrationTest`: end-to-end MockMvc tests with `@SpringBootTest` and `application-test.yml` (H2 in
  PostgreSQL mode).

## Future improvements

- Add authentication and role-based authorization for customers and support agents.
- Introduce optimistic locking (`@Version`) for concurrent ticket updates.
- Add SLA deadlines, escalation policies, and notification delivery.
- Add OpenAPI/Swagger documentation and contract tests.
- Add database migrations with Flyway and structured observability/metrics.
- Expand integration coverage for every endpoint and database constraint.

## Author

**Baruch B.D.G**

Junior Backend Java Developer

- GitHub: [Profile](https://github.com/barubdg)
- LinkedIn: [Profile](https://www.linkedin.com/in/barubdg/)

---

This project was developed as part of my backend development portfolio to demonstrate my skills in Java, Spring Boot, REST API development, and database management.*