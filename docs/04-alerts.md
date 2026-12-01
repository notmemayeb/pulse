# Milestone 4: Down/recovered states, auto-pause and webhook alerts

**Goal:** Pulse knows when a monitor is down, sends a webhook alert when that changes, and pauses monitors that keep failing.

**What you'll refresh:** state machines, rich domain models, sealed interfaces, Spring application events, `@TransactionalEventListener`, `@Async`, retries with backoff.

**Read first:**
- [Spring: application events](https://docs.spring.io/spring-framework/reference/core/beans/context-introduction.html#context-functionality-events)
- [Transaction-bound events](https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html)

## The rules

| Setting | Default | Meaning |
|---|---|---|
| `pulse.down-after` | 3 | consecutive failures before a monitor is `DOWN` |
| `pulse.pause-after` | 20 | consecutive failures before a monitor is paused automatically |
| `pulse.alerts.webhook-url` | — | where alerts go |

The health states are:

```
          3 failures in a row
   UP ───────────────────────────▶ DOWN
   ▲                                │
   └──────── 1 success ─────────────┘
                                    │ 20 failures in a row
                                    ▼
                         state = PAUSED (automatic)
```

**Alerts are sent only on transitions** (UP→DOWN, DOWN→UP, auto-pause), never on every failure. A monitor that's been down for an hour should produce one alert, not 720. Too many alerts, and people stop reading them; this is called *alert fatigue*.

Draw this on paper before you write any code.

---

## Step 1: Migration V4

Add a `health` column to `monitor`: `'UNKNOWN'`, `'UP'` or `'DOWN'`, not null, defaulting to `'UNKNOWN'`.

## Step 2: Put the transition logic in the entity

Add a method to `Monitor`:

```java
List<MonitorEvent> applyOutcome(boolean success, Instant now, int downAfter, int pauseAfter)
```

It updates the counters, health and state, and returns what happened. Most calls return an empty list.

Model the events as a **sealed interface** with records:

```java
sealed interface MonitorEvent permits MonitorDown, MonitorRecovered, MonitorAutoPaused { }
```

Later, a `switch` over a `MonitorEvent` must handle every type, or it won't compile. That's the point of `sealed`.

Unit-test `applyOutcome` without Spring. Cover: 2 failures → nothing; the 3rd failure → `MonitorDown`; the 4th → nothing; a success → `MonitorRecovered`; the 20th failure → `MonitorAutoPaused`, and the state becomes `PAUSED`.

Then move the counter logic you wrote in `CheckRecorder` during milestone 2 into this method. Having the rules in one place makes them easy to test.

## Step 3: Publish events

In `CheckRecorder`, publish every returned event with `ApplicationEventPublisher.publishEvent(...)`.

## Step 4: Listen after commit

Write a listener using `@TransactionalEventListener(phase = AFTER_COMMIT)`.

Why after commit: if the transaction rolls back, the monitor never actually went down, and you shouldn't tell anyone it did. A plain `@EventListener` runs inside the transaction, before you know whether it will commit.

## Step 5: WebhookNotifier

The notifier POSTs JSON to `pulse.alerts.webhook-url`, for example:

```json
{ "event": "DOWN", "monitorId": 7, "name": "API", "url": "https://...", "consecutiveFailures": 3, "at": "2026-12-03T10:15:00Z" }
```

- Build the `event` field with a `switch` over the sealed interface.
- Reuse the `HttpClient` bean.
- Retry up to 3 times, waiting 1, 2 and then 4 seconds. If every attempt fails, log it and give up.
- Don't let a slow webhook slow down the checks. Make the listener `@Async` and add `@EnableAsync`. With virtual threads enabled, `@Async` runs on virtual threads.
- Read the webhook settings into a `@ConfigurationProperties` record instead of scattering `@Value` around.

## Step 6: Try it

Point the webhook at [webhook.site](https://webhook.site) or an n8n webhook node. From n8n you can forward alerts to Telegram or Discord, which makes a nice demo. Stop your local `python3 -m http.server` and watch DOWN arrive after 3 checks, then start it again and watch RECOVERED.

## Step 7: Test the notifier

Start a local `HttpServer` that records the requests it receives. Check that the payload is correct, and that the notifier retries when the server returns 500.

## Done when

- [ ] The transition table is covered by unit tests
- [ ] One alert per transition, never repeated
- [ ] Auto-pause works, and `POST /resume` resets the counters
- [ ] A slow or broken webhook doesn't delay checks
- [ ] Commits, for example `feat: health state machine on Monitor`, `feat: monitor events`, `feat: webhook notifier with retries`, `test: transition rules`

## Interview questions

- Why `AFTER_COMMIT`? What if the app crashes after the commit but before the webhook is sent? This leads to the **transactional outbox** pattern; know it by name and roughly how it works.
- Your webhook is delivered *at least once*. What does that mean for whoever receives it? The term is idempotency.
- Why use a sealed interface instead of a plain enum for events?
- What is alert fatigue?
