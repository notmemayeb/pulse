# Milestone 1: Monitors REST API

**Goal:** create, read, update, delete, pause and resume monitors through a REST API, with validation, clean error responses and Swagger docs.

**What you'll refresh:** layered architecture, JPA entities, Spring Data repositories, DTOs, Bean Validation, `@Transactional`, error handling, MockMvc tests.

**Read first:**
- [Spring Data JPA: getting started](https://docs.spring.io/spring-data/jpa/reference/jpa/getting-started.html)
- [Spring MVC: annotated controllers](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller.html)
- [Error responses (ProblemDetail)](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html)

The layers, and what each one does:

```
MonitorController   HTTP in and out: DTOs, status codes, validation. No business logic.
MonitorService      Business rules and transactions. Knows nothing about HTTP.
MonitorRepository   Database access. Spring Data generates the implementation.
Monitor (entity)    A table row as a Java object.
```

---

## Step 1: The first migration

Create `src/main/resources/db/migration/V1__create_monitor.sql` and write the `CREATE TABLE monitor` statement yourself, using the columns from PLAN.md. Things to decide:

- **Primary key:** `bigint generated always as identity`. It's simple and fast. UUIDs are the alternative; write down why you chose one or the other.
- **Timestamps:** use `timestamptz`, not `timestamp`. Look up the difference.
- **Constraints:** `not null` where it applies, plus `check` constraints for the ranges (`interval_seconds between 10 and 3600`, and `state in ('ACTIVE','PAUSED')`). Validation in Java can be bypassed; constraints in the database cannot.

Don't add `last_checked_at` or `consecutive_failures` yet. Milestone 2 adds them in a new migration, because a migration that has already run must never be edited.

Restart the app and check the table with `docker compose exec postgres psql -U <user> <db>`, then `\d monitor`. Also look at the `flyway_schema_history` table.

## Step 2: The entity

Write `Monitor` as a JPA entity:

- `@Entity`, plus `@Id` with `@GeneratedValue(strategy = GenerationType.IDENTITY)`.
- `state` and `method` are Java enums. Use `@Enumerated(EnumType.STRING)`. Find out what goes wrong with the default, `ORDINAL`, when someone reorders the enum.
- JPA needs a no-arguments constructor, which can be `protected`. Add a public constructor that takes the required fields.
- Don't add setters for every field. Add methods with meaning, like `pause()`, `resume()` and `update(...)`. This "rich" entity design pays off in milestone 4.
- You can't make an entity a record. Find out why.

To set timestamps, inject a `java.time.Clock` bean instead of calling `Instant.now()` directly. Tests can then control time, which you'll need in milestone 2. Declare the bean once in a `@Configuration` class: `Clock.systemUTC()`.

<details><summary>Hint: the column names don't match</summary>

Spring Boot's default naming strategy maps `intervalSeconds` to `interval_seconds` automatically, so you rarely need `@Column(name = ...)`. If `validate` fails at startup, read the error: it names the column it can't find and the type it expected.
</details>

## Step 3: The repository

```java
public interface MonitorRepository extends JpaRepository<Monitor, Long> { }
```

That's all for now. Read about *derived query methods*: you'll write one in milestone 2.

## Step 4: DTOs as records

Never return entities from controllers. Find two reasons why. Hints: lazy loading, and API stability.

- `CreateMonitorRequest(name, url, method, expectedStatus, intervalSeconds, timeoutMs)`, with validation:
  - `name`: `@NotBlank` and `@Size(max = 100)`
  - `url`: `@NotBlank` and `@URL` from Hibernate Validator. Also check in code that the scheme is `http` or `https`.
  - number ranges: `@Min` and `@Max`, the same ranges as your SQL `check` constraints
  - `method`, `expectedStatus`, `intervalSeconds` and `timeoutMs` are optional, with defaults of `GET`, 200, 60 and 5000. Decide where the defaults live and write the decision down.
- `UpdateMonitorRequest`: use `PUT`, which replaces the whole resource. It's simpler than `PATCH`. Know the difference for interviews.
- `MonitorResponse`, with a `static MonitorResponse from(Monitor m)` factory method.

## Step 5: The service

`MonitorService` has the methods `create`, `list`, `get`, `update`, `delete`, `pause` and `resume`.

- Use constructor injection, with no `@Autowired` on fields. Find out why this is preferred: think about tests and `final` fields.
- `get` throws your own `MonitorNotFoundException(id)` when the monitor doesn't exist. Use `findById(id).orElseThrow(...)`.
- Put `@Transactional` on methods that write, and `@Transactional(readOnly = true)` on methods that read.
- Notice that `update`, `pause` and `resume` don't need to call `save()`. Find out why: the term is *dirty checking*.

## Step 6: The controller

`@RestController` with `@RequestMapping("/api/monitors")`.

- `POST` returns **201 Created** with a `Location: /api/monitors/{id}` header. Use `ResponseEntity.created(uri)` and `ServletUriComponentsBuilder`.
- `DELETE` returns **204 No Content**.
- Mark request bodies with `@Valid @RequestBody`.

## Step 7: Error responses

Set `spring.mvc.problemdetails.enabled: true`. Spring then returns errors in the [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) format.

Write a `@RestControllerAdvice` class with an `@ExceptionHandler` for `MonitorNotFoundException` that returns `ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ...)`.

Check what a validation error looks like now. If it doesn't list which fields failed, extend your advice class by overriding `handleMethodArgumentNotValid` from `ResponseEntityExceptionHandler`.

## Step 8: Try it by hand

Write a `requests.http` file (IntelliJ HTTP client), or keep a list of `curl` commands, and commit it. It should cover:

- create a monitor (201)
- create one with an empty name or `interval_seconds: 1` (400)
- get one with an id that doesn't exist (404)
- pause, resume and delete

## Step 9: Swagger docs

Add the `springdoc-openapi-starter-webmvc-ui` dependency. Check the springdoc README for the version that matches your Spring Boot version, because Boot 4 needs springdoc 3.x. Then open `http://localhost:8080/swagger-ui.html`.

## Step 10: Your first test

Write `MonitorControllerTest` with `@WebMvcTest(MonitorController.class)`. This starts only the web layer, without a database. Replace the service with `@MockitoBean MonitorService`. Test:

- `POST` with valid input → 201 and a `Location` header
- `POST` with invalid input → 400
- `GET` with a missing id → 404

Use `MockMvc` with `jsonPath(...)` assertions.

## Done when

- [ ] Every endpoint works from `requests.http`
- [ ] Invalid input returns 400 with the failing fields, and an unknown id returns 404 as a ProblemDetail
- [ ] Swagger UI shows the API
- [ ] `MonitorControllerTest` passes
- [ ] About 5–8 small commits, for example `feat: add monitor table migration`, `feat: add Monitor entity and repository`, `feat: monitors CRUD endpoints`, `feat: ProblemDetail error handling`, `test: MonitorController web tests`

## Interview questions

- Why use DTOs instead of returning entities?
- What's the difference between PUT and PATCH? Why return 201 with a `Location` header?
- How does `@Transactional` work under the hood? What happens when a method calls another `@Transactional` method in the same class (self-invocation)?
- What is dirty checking?
- Why store enums with `EnumType.STRING`?
