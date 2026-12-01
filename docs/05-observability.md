# Milestone 5: Metrics, Prometheus and Grafana

**Goal:** one `docker compose up` starts Pulse, Postgres, Prometheus and Grafana, with a dashboard already loaded.

This is your strongest area from work. Here you show you can set it up from scratch.

**What you'll refresh:** Micrometer meter types, tags and cardinality, Actuator, how Prometheus scrapes, Grafana provisioning, Dockerfiles.

**Read first:**
- [Spring Boot: metrics](https://docs.spring.io/spring-boot/reference/actuator/metrics.html)
- [Micrometer concepts](https://docs.micrometer.io/micrometer/reference/concepts.html)
- [Grafana provisioning](https://grafana.com/docs/grafana/latest/administration/provisioning/)

---

## Step 1: Prometheus endpoint

Add `micrometer-registry-prometheus` and expose the endpoint:

```yaml
management.endpoints.web.exposure.include: health,info,prometheus
```

Open `/actuator/prometheus`. You already get JVM, Tomcat, HTTP request and Hikari pool metrics without writing anything. Find the `hikaricp_connections_active` and `http_server_requests_seconds` metrics.

## Step 2: Your own metrics

Inject `MeterRegistry` where you need it:

| Metric | Type | Tags | Where |
|---|---|---|---|
| `pulse.check.duration` | Timer, with `publishPercentileHistogram()` | `monitor`, `outcome` (success or failure) | `CheckRecorder` |
| `pulse.alerts.sent` | Counter | `event`, `result` (delivered or failed) | `WebhookNotifier` |
| `pulse.monitors` | Gauge | `health` | registered once, reads counts from the database |
| `pulse.monitor.score` | Gauge | `monitor` | registered once per monitor |

**Cardinality:** every distinct combination of tag values is a separate time series in Prometheus. Tagging by monitor name is fine for dozens of monitors. Never tag with free-form values such as full URLs, error messages or user ids. Be ready to explain this.

## Step 3: Dockerfile

Write a multi-stage `Dockerfile`:

1. A **build** stage with a Maven + JDK 21 image that runs `./mvnw -B package -DskipTests`.
2. A **run** stage with `eclipse-temurin:21-jre` that copies in only the jar.

Run as a non-root user. Copy `pom.xml` and download dependencies *before* copying `src/`, so Docker caches that layer.

Bonus: read about Spring Boot's layered jars and `java -Djarmode=tools`.

## Step 4: Extend compose.yaml

Add three services:

- **`pulse`**: built from your Dockerfile. The datasource URL now uses the service name, `jdbc:postgresql://postgres:5432/...`, set through environment variables. Use `depends_on` with a healthcheck on Postgres.
- **`prometheus`**: mount a `prometheus/prometheus.yml` with one scrape job pointing at `pulse:8080/actuator/prometheus`, every 15 seconds.
- **`grafana`**: mount `grafana/provisioning/datasources/` (the Prometheus datasource) and `grafana/provisioning/dashboards/` (a provider config plus your dashboard JSON).

## Step 5: The dashboard

Build it in Grafana's UI, export the JSON, and save it in the repo. Suggested panels:

- checks per second, by outcome: `rate(...)`
- p95 check latency per monitor: `histogram_quantile(0.95, sum by (le, monitor) (rate(pulse_check_duration_seconds_bucket[5m])))`
- current score per monitor, as a table or bar gauge
- monitors down, as a stat panel that turns red above 0
- JVM heap, and Hikari active connections

## Step 6: The one-command test

```bash
docker compose down -v && docker compose up --build
```

Starting from nothing, the dashboard should fill with data within a minute. Take a screenshot for the README.

## Done when

- [ ] `docker compose up --build` from a clean clone gives a working dashboard
- [ ] Custom metrics appear in `/actuator/prometheus`
- [ ] Dashboard JSON and provisioning files are committed
- [ ] Commits, for example `feat: custom Micrometer metrics`, `build: multi-stage Dockerfile`, `feat: Prometheus and Grafana in compose`, `feat: Grafana dashboard`

## Interview questions

- What's the difference between a counter, a gauge and a timer?
- Why use histogram buckets instead of percentiles computed in the app? Hint: can you average two p95 values?
- Prometheus pulls metrics; other systems receive pushes. What are the pros and cons of each?
- What is cardinality, and how does it break Prometheus?
