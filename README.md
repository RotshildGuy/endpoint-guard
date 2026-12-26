# Endpoint Guard

A backend service for an endpoint protection platform, built with **Java 21 and Spring Boot 3**.

Endpoint agents register with the server, send heartbeats, and report security activity they see on the machine
(ransomware attempts, exploit attempts, suspicious processes, and AI tool usage). For every report, the server
decides whether the agent should **block** the activity or only **alert**, based on the protection policy assigned
to that agent. A critical threat isolates the agent automatically. Security teams get an exposure summary of the
last hours.

## Features

- **Agent management**: idempotent registration per hostname, heartbeats, automatic OFFLINE detection by a
  scheduled job, isolation and release.
- **Protection policies**: DETECT or PREVENT mode, plus an allow list for AI tools. Agents learn about policy
  changes from the policy version returned on every heartbeat (optimistic locking with `@Version`).
- **Decision engine**: PREVENT mode blocks HIGH and CRITICAL threats. Unsanctioned AI tools are blocked when the
  policy says so. The rules live in one class with no persistence code, so they are unit tested directly.
- **Event-driven isolation**: storing an event publishes a `SecurityEventRecorded` event. A listener isolates the
  agent on CRITICAL severity, inside the same transaction. The reporting code does not know about the listener,
  so the same message could move to a Kafka topic.
- **Exposure dashboard**: events by severity, blocked count, top AI tools in use, riskiest agents, agents by status.
- **Consistent errors**: every error is an RFC 7807 problem response, with field errors on validation failures.

## Tech stack

Java 21, Spring Boot 3 (Web, Data JPA, Validation, Actuator), Hibernate, H2 (local) / PostgreSQL (Docker, not tested yet),
JUnit 5, MockMvc, AssertJ, Docker, GitHub Actions.

## Architecture

```
agent (endpoint)                          security team
   |  register / heartbeat / report           |  policies / events / dashboard
   v                                          v
 AgentController   SecurityEventController   PolicyController   DashboardController
        |                 |                        |                   |
   AgentService    SecurityEventService ---> DecisionEngine     DashboardService
        |                 |  publishes SecurityEventRecorded           |
        |                 v                                            |
        |          CriticalThreatListener (isolates agent)             |
        v                 v                                            v
                       JPA repositories  ->  H2 / PostgreSQL
```

## API

| Method | Path | Description |
|---|---|---|
| POST | `/api/agents` | Register an agent (201 new, 200 existing hostname) |
| GET | `/api/agents?status=` | List agents, optionally by status |
| GET | `/api/agents/{id}` | Get one agent |
| POST | `/api/agents/{id}/heartbeat` | Heartbeat; returns status and current policy version |
| GET | `/api/agents/{id}/policy` | Policy the agent should enforce |
| PUT | `/api/agents/{id}/policy` | Assign a policy to an agent |
| POST | `/api/agents/{id}/release` | Release an isolated agent |
| POST | `/api/agents/{id}/events` | Report activity; returns BLOCKED or ALERTED |
| GET | `/api/events?agentId=&severity=&page=&size=` | Search events, newest first |
| GET/POST | `/api/policies` | List or create policies |
| GET/PUT | `/api/policies/{id}` | Get or update a policy |
| GET | `/api/dashboard/exposure?hours=24` | Exposure summary |

## Run locally

Requires Java 21 and Maven.

```bash
mvn spring-boot:run
```

The app starts on `http://localhost:8080` with an in-memory H2 database and a `default` policy.

A PostgreSQL setup with Docker Compose is included, but it has not been tested yet. The tests and local runs use H2:

```bash
docker compose up --build
```

## Try it

```bash
# register an agent
curl -s -X POST localhost:8080/api/agents -H 'Content-Type: application/json' \
  -d '{"hostname":"finance-laptop-07","os":"Windows 11","agentVersion":"1.4.2"}'

# report a ransomware attempt -> BLOCKED by the default policy
curl -s -X POST localhost:8080/api/agents/1/events -H 'Content-Type: application/json' \
  -d '{"type":"RANSOMWARE_ATTEMPT","severity":"HIGH","processName":"invoice.exe"}'

# report use of an AI tool that is not on the allow list -> BLOCKED
curl -s -X POST localhost:8080/api/agents/1/events -H 'Content-Type: application/json' \
  -d '{"type":"AI_TOOL_USAGE","severity":"LOW","processName":"chrome.exe","aiTool":"shadow-llm"}'

# report a critical exploit -> agent is ISOLATED
curl -s -X POST localhost:8080/api/agents/1/events -H 'Content-Type: application/json' \
  -d '{"type":"EXPLOIT_ATTEMPT","severity":"CRITICAL","processName":"winword.exe"}'

# exposure summary for the last 24 hours
curl -s 'localhost:8080/api/dashboard/exposure?hours=24'
```

## Tests

```bash
mvn test
```

- `DecisionEngineTest` – the block/alert rules.
- `AgentLifecycleTest` – agent status transitions (online, offline, isolated, released).
- `EndpointGuardApiTest` – end-to-end API tests with MockMvc against H2.

## Possible next steps

- Publish `SecurityEventRecorded` to Kafka instead of the in-process event bus.
- Authenticate agents (per-agent API keys or mTLS) and admins.
- Database migrations with Flyway instead of `ddl-auto`.
