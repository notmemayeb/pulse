# Milestone 2: Running checks

**Goal:** Pulse checks every active monitor on its own interval and saves each result.

**What you'll refresh:** `@Scheduled`, `java.net.http.HttpClient`, virtual threads, timeouts, transaction boundaries, native SQL queries, testing with an injected `Clock`.

**Read first:**
- [Task execution and scheduling](https://docs.spring.io/spring-framework/reference/integration/scheduling.html)
- [JEP 444: Virtual Threads](https://openjdk.org/jeps/444). Read the "Motivation" and "Pinning" sections at least.
- [HttpClient Javadoc](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/HttpClient.html)

## The design

One `@Scheduled` method, the **tick**, runs every 5 seconds. It:

1. finds the monitors that are due: `ACTIVE`, and either never checked or last checked at least `interval_seconds` ago,
2. checks each one on its own virtual thread,
3. saves each result.

Why not one scheduled job per monitor? Monitors are data created at runtime through the API, not code. Turning data into scheduled jobs means adding, cancelling and rescheduling them by hand, while one tick that queries "who's due?" stays simple and survives restarts.

---

## Step 1: Migration V2

Create `V2__checks.sql`. It should:

- add `last_checked_at timestamptz` and `consecutive_failures int not null default 0` to `monitor`,
- create the `check_result` table from PLAN.md, with `monitor_id` as a foreign key to `monitor(id)` with `on delete cascade`,
- add an index on `check_result (monitor_id, checked_at desc)`. Your most common query is "the latest checks for monitor X". Run it with `EXPLAIN` later and see the index being used.

Add the two new fields to the `Monitor` entity.

## Step 2: The CheckResult entity

Map `monitor_id` with `@ManyToOne(fetch = FetchType.LAZY)`. The default for `@ManyToOne` is `EAGER`; find out why that default causes trouble.

## Step 3: Find the monitors that are due

JPQL can't easily do "timestamp plus N seconds", so write a native query in the repository:

```java
@Query(value = "...", nativeQuery = true)
List<Monitor> findDue(Instant now);
```

<details><summary>Hint</summary>

In Postgres, `make_interval(secs => interval_seconds)` turns a number into an interval, so the condition is `last_checked_at + make_interval(secs => interval_seconds) <= :now`. Don't forget the monitors where `last_checked_at is null`.
</details>

Pass `now` in from the `Clock`; don't use the database's `now()`. Tests then control time.

## Step 4: HttpChecker

Write a component with `CheckOutcome check(Monitor m)`. `CheckOutcome` is a record: `(boolean success, Integer statusCode, long latencyMs, String error)`.

- Create **one** `HttpClient` as a bean and reuse it. It's thread-safe and keeps a connection pool. Set `connectTimeout` and `followRedirects(NORMAL)`.
- Set the timeout per request: `HttpRequest.newBuilder(...).timeout(Duration.ofMillis(m.getTimeoutMs()))`.
- Use `BodyHandlers.discarding()`. You need the status code, not the body.
- Measure time with `System.nanoTime()`, not `currentTimeMillis()`. Find out why: the term is *monotonic clock*.
- It's a failure if the status isn't `expectedStatus`, or if any exception happens. Catch `HttpTimeoutException` and `IOException` and keep a short error message.
- If you catch `InterruptedException`, call `Thread.currentThread().interrupt()` before returning. Know why for interviews.

## Step 5: CheckScheduler

```java
@Scheduled(fixedDelayString = "${pulse.tick:5s}")
void tick() { ... }
```

- Add `@EnableScheduling` to a configuration class.
- Understand the difference between `fixedDelay`, `fixedRate` and `cron`. Use `fixedDelay`: the next tick starts 5 seconds after the previous one *finished*, so ticks never overlap.
- Run the checks with `Executors.newVirtualThreadPerTaskExecutor()` in try-with-resources. Closing the executor waits for every task to finish, so the tick ends only when all its checks are done. That's another reason ticks can't overlap.
- Every check has a timeout, so a tick can't take longer than the slowest monitor's timeout.

Why virtual threads? A check spends almost all its time waiting on the network. With platform threads, 1,000 monitors would need 1,000 heavy OS threads or a bounded pool that queues checks. Virtual threads are cheap enough to have one per check.

## Step 6: CheckRecorder: save the result

Write a **separate** service with a `@Transactional` method `record(Long monitorId, CheckOutcome outcome)`. It:

1. loads the monitor,
2. sets `lastCheckedAt`, and sets `consecutiveFailures` back to 0 on success or adds 1 on failure,
3. saves a `CheckResult`.

Two important rules:

- **The HTTP call happens outside the transaction.** A transaction holds a database connection. Hikari's default pool has 10 connections, so if 50 checks each held a connection while waiting 5 seconds on the network, the whole app would stall. The order is: check (no transaction), then record (short transaction).
- **`record` must be on a different bean from the scheduler.** `@Transactional` works through a proxy, and a call from inside the same class skips the proxy. This is the self-invocation trap from milestone 1, in practice.

## Step 7: The checks endpoint

Add `GET /api/monitors/{id}/checks?limit=50`, newest first. Try a derived query such as `findByMonitorIdOrderByCheckedAtDesc(Long id, Limit limit)`, or use `Pageable`.

## Step 8: Try it by hand

Run a local target with `python3 -m http.server 9000`, plus a few public URLs. Create monitors that should succeed, return 404 (a wrong path), time out (a 1 ms timeout against a slow site) and fail to connect (a port where nothing is listening). Watch the rows appear in `check_result`.

## Step 9: Test the HttpChecker

Use the JDK's built-in `com.sun.net.httpserver.HttpServer`, so you don't need another library. In the test, start it on port 0 (a random free port) with handlers for `/ok` (200), `/fail` (500) and `/slow` (sleeps 2 seconds). Then assert on the `CheckOutcome` for each.

## Done when

- [ ] Monitors get checked on their own interval, and paused ones don't
- [ ] Results appear in the database and through `/checks`
- [ ] Timeouts and connection errors are saved as failures with an error message
- [ ] `HttpCheckerTest` passes
- [ ] Commits, for example `feat: check_result migration`, `feat: HttpChecker`, `feat: scheduler with virtual threads`, `feat: checks endpoint`, `test: HttpChecker against local server`

## Interview questions

- What's the difference between platform threads and virtual threads? When don't virtual threads help? Think about CPU-heavy work, and pinning on `synchronized` in Java 21, which JDK 24 fixed.
- Why shouldn't you hold a database transaction open during a network call?
- What's the difference between `fixedDelay` and `fixedRate`?
- **The big one:** how would you run 3 instances of Pulse without checking each monitor 3 times? Answers: `SELECT ... FOR UPDATE SKIP LOCKED`, ShedLock, or splitting monitors across instances.
