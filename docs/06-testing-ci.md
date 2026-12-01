# Milestone 6: Integration tests and CI

**Goal:** tests run against a real Postgres started by Testcontainers, and GitHub Actions runs them on every push.

**What you'll refresh:** the test pyramid, `@SpringBootTest`, Testcontainers and `@ServiceConnection`, making scheduled code testable, GitHub Actions.

**Read first:**
- [Spring Boot: Testcontainers](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html)
- [GitHub Actions: building and testing Java with Maven](https://docs.github.com/en/actions/use-cases-and-examples/building-and-testing/building-and-testing-java-with-maven)

## What you have so far

| Level | Tests | Speed |
|---|---|---|
| Unit | `ScorerTest`, `Monitor` transitions, `HttpCheckerTest`, `WebhookNotifier` | milliseconds |
| Slice | `MonitorControllerTest` (`@WebMvcTest`) | about 1 second |
| Integration | **this milestone** | seconds, with Docker |

---

## Step 1: Postgres for tests

If you selected Testcontainers in start.spring.io, there may already be a `TestcontainersConfiguration` class. Otherwise, write one as a `@TestConfiguration` with a `@Bean @ServiceConnection` method returning a `PostgreSQLContainer` (for example `postgres:17`, the same version as compose).

`@ServiceConnection` sets the datasource properties for you. Import this configuration in `PulseApplicationTests`. `contextLoads` no longer needs compose running.

Flyway runs all your migrations against the real database, and `ddl-auto: validate` checks the entities against the result. **That's a schema test you get for free.**

Why not the H2 in-memory database? Your due-monitors query uses Postgres's `make_interval`, which H2 doesn't support. Testing against a different database from production hides bugs.

## Step 2: Make the scheduler testable

You don't want the 5-second tick firing randomly during tests. Two options:

- Put `@EnableScheduling` on its own config class with `@ConditionalOnProperty(name = "pulse.scheduling.enabled", havingValue = "true", matchIfMissing = true)`, and set the property to `false` in tests.
- Or set `pulse.tick` to something very long in tests.

In tests, call `checkScheduler.tick()` directly. Tests should never `Thread.sleep()` while waiting for a scheduler.

## Step 3: Control time

In tests, replace the `Clock` bean with a clock you can move forward, using a `@TestConfiguration` and `@Primary`. With it you can test "not due yet, then due 60 seconds later" without waiting.

<details><summary>Hint: a clock you can move</summary>

Make a small class that extends `java.time.Clock`. Give it an `Instant` field and an `advance(Duration)` method, and return that field from `instant()`.
</details>

## Step 4: One end-to-end test

`MonitoringFlowIT`, with `@SpringBootTest`, Testcontainers and a local `HttpServer` as the target. It should:

1. create a monitor through the API (`MockMvc` or `RestClient`) pointing at a target that returns 500,
2. call `tick()` 3 times, advancing the clock between calls,
3. assert that there are 3 failed rows in `check_result`, that health is `DOWN`, and that the webhook server received one `DOWN` event,
4. switch the target to return 200, then tick, then assert `RECOVERED`.

This one test proves most of the system works together.

## Step 5: GitHub Actions

Create `.github/workflows/ci.yml`:

- run on `push` and `pull_request`
- `actions/checkout`
- `actions/setup-java` with `distribution: temurin`, `java-version: 21` and `cache: maven`
- `./mvnw -B verify`

GitHub's `ubuntu-latest` runners have Docker, so Testcontainers works with no extra setup. Add the CI badge to the top of the README.

Optional: add a second job that builds the Docker image, to check the Dockerfile still works.

## Done when

- [ ] `./mvnw verify` passes with nothing running locally except Docker
- [ ] The end-to-end test covers create → fail → DOWN → recover
- [ ] CI is green, and the badge is in the README
- [ ] Commits, for example `test: Testcontainers Postgres`, `test: end-to-end monitoring flow`, `ci: GitHub Actions build`

## Interview questions

- What's the difference between unit, slice and integration tests? When do you write which?
- Why Testcontainers instead of H2?
- How do you test code that depends on time or schedules?
- What makes tests flaky, and how did you avoid it here?
