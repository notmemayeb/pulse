# Milestone 6: Integration tests

**Goal:** one end-to-end test proves that the whole flow works: create → fail → DOWN → recover. Testcontainers and CI have been set up since milestone 0, so this milestone is about writing integration tests well.

**What you'll refresh:** the test pyramid, `@SpringBootTest`, Testcontainers and `@ServiceConnection`, making scheduled code and time testable.

**Read first:**
- [Spring Boot: Testcontainers](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html)

## What you have so far

| Level | Tests | Speed |
|---|---|---|
| Unit | `ScorerTest`, `Monitor` transitions, `HttpCheckerTest`, `WebhookNotifier` | milliseconds |
| Slice | `MonitorControllerTest` (`@WebMvcTest`) | about 1 second |
| Integration | **this milestone** | seconds, with Docker |

---

## Step 1: What Testcontainers already gives you

Since milestone 0, every `@SpringBootTest` that imports `TestcontainersConfiguration` runs against a real Postgres.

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

## Step 5: CI extras

CI has run since milestone 0. Now:

- Check how long the run takes. If it's slow, find out whether Maven caching is working.
- Optional: add a second job that builds the Docker image from milestone 5, so a broken Dockerfile fails the pull request.

## Done when

- [ ] `./mvnw verify` passes with nothing running locally except Docker
- [ ] The end-to-end test covers create → fail → DOWN → recover
- [ ] CI is still green
- [ ] Commits, for example `test: make scheduler and clock testable`, `test: end-to-end monitoring flow`

## Interview questions

- What's the difference between unit, slice and integration tests? When do you write which?
- Why Testcontainers instead of H2?
- How do you test code that depends on time or schedules?
- What makes tests flaky, and how did you avoid it here?
