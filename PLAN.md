# Pulse: build plan

This is a learning project with two goals:

1. Get back into writing code by hand: Java, Spring Boot, SQL, Docker.
2. End up with a public project that shows backend and platform skills in a CV, a portfolio and interviews.

At about 1–1.5 hours a day, it takes around 4 weeks.

---

## Rules

1. **Type every line yourself.** Turn off AI autocomplete in your IDE for this project. In IntelliJ, that's *Settings → Editor → General → Inline Completion* and any Copilot or AI plugin. Plain code completion (method names, imports) is fine.
2. **Read the docs before searching for answers.** Each guide links the official docs. Learning to find things in the Spring docs is part of the exercise.
3. **Hints are folded.** Open one only after you've been stuck for about 15 minutes. The hints show the shape of a solution, not the solution.
4. **Ask Claude for reviews and hints, not code.** Example prompts:
   - "I'm on docs/02 step 5. Review my `CheckScheduler`, but don't rewrite it. Tell me what's wrong and why."
   - "Give me a smaller hint for step 3. Don't show code."
   - "Ask me the interview questions for milestone 1 and grade my answers."
5. **Commit small and often.** Use one commit per step, with [Conventional Commits](https://www.conventionalcommits.org/) messages (`feat:`, `fix:`, `test:`, `chore:`, `docs:`). A steady history over weeks looks real, and it is.
6. **Write down decisions.** Whenever you choose between two options, add a line to the "Design decisions" section of the README. It becomes your interview script.

---

## Milestones

Tick the boxes as you go.

| # | Milestone | Guide | Days |
|---|---|---|---|
| 0 | [ ] Setup: empty Spring Boot app with Postgres in Docker, Testcontainers and CI | [docs/00-setup.md](docs/00-setup.md) | 1 |
| 1 | [ ] Monitors REST API: create, read, update, delete, validation, OpenAPI | [docs/01-monitors-api.md](docs/01-monitors-api.md) | 3–4 |
| 2 | [ ] Running checks: scheduler, HTTP client, virtual threads | [docs/02-checks.md](docs/02-checks.md) | 3–4 |
| 3 | [ ] Scoring and grades | [docs/03-scoring.md](docs/03-scoring.md) | 2 |
| 4 | [ ] Down/recovered states, auto-pause and webhook alerts | [docs/04-alerts.md](docs/04-alerts.md) | 3 |
| 5 | [ ] Metrics, Prometheus and a Grafana dashboard in one `docker compose up` | [docs/05-observability.md](docs/05-observability.md) | 3 |
| 6 | [ ] End-to-end integration tests | [docs/06-testing-ci.md](docs/06-testing-ci.md) | 2 |
| 7 | [ ] Deploy to AWS | [docs/07-aws.md](docs/07-aws.md) | 3–4 |
| 8 | [ ] Polish: README, diagram, screenshots, v1.0.0 | [docs/08-polish.md](docs/08-polish.md) | 1–2 |

Write unit tests as you go, starting in milestone 1. CI runs all of them on every pull request from milestone 0 onwards. Milestone 6 adds the heavier end-to-end test.

---

## Design overview

### What Pulse stores

**monitor:** one endpoint to watch.

| Column | Meaning |
|---|---|
| id | primary key |
| name | display name |
| url | what to call |
| method | `GET` or `HEAD` |
| expected_status | for example 200 |
| interval_seconds | how often to check (10–3600) |
| timeout_ms | how long to wait (100–30000) |
| state | `ACTIVE` or `PAUSED` |
| created_at, updated_at | timestamps |

Milestones 2–4 add more columns: `last_checked_at`, `consecutive_failures`, `health`, `score` and `grade`.

**check_result:** one row per check.

| Column | Meaning |
|---|---|
| id | primary key |
| monitor_id | the monitor that was checked |
| checked_at | when |
| success | true or false |
| status_code | HTTP status, null on network errors |
| latency_ms | how long the call took |
| error | error message, null on success |

### API

```
POST   /api/monitors              create a monitor           → 201 + Location header
GET    /api/monitors              list monitors
GET    /api/monitors/{id}         get one monitor            → 404 if it doesn't exist
PUT    /api/monitors/{id}         replace a monitor
DELETE /api/monitors/{id}         delete a monitor           → 204
POST   /api/monitors/{id}/pause   pause a monitor
POST   /api/monitors/{id}/resume  resume a monitor
GET    /api/monitors/{id}/checks  recent check results, newest first
```

### How it fits together

```
           REST API (controllers)
                  │
            MonitorService ───────────── PostgreSQL (Flyway migrations)
                  │                             ▲
   every 5 s: CheckScheduler                    │
      ├─ finds monitors that are due            │
      ├─ HttpChecker calls each one on a virtual thread
      └─ CheckRecorder saves the result, updates health and score
                  │
                  ├─ on a state change: event → WebhookNotifier → your webhook
                  └─ Micrometer metrics → /actuator/prometheus → Prometheus → Grafana
```

---

## Java 21 features you'll use

| Feature | Where |
|---|---|
| Records | DTOs (`CreateMonitorRequest`), `CheckOutcome`, `Score` |
| Enums with methods | `Grade.fromScore(...)`, `MonitorState` |
| Sealed interfaces and switch pattern matching | Alert events in milestone 4 |
| Virtual threads | Running checks in milestone 2 |
| `java.net.http.HttpClient` | Running checks and sending webhooks |
| `Optional`, streams, `var`, text blocks | Everywhere |

Each of these makes a good interview talking point.

---

## Ideas for after v1

Only start these once v1.0.0 is tagged.

- Run several Pulse instances without double-checking: `SELECT ... FOR UPDATE SKIP LOCKED` or ShedLock.
- Per-monitor webhooks, with an HMAC signature on each payload.
- A small React status page.
- Data retention and downsampling of old check results.
