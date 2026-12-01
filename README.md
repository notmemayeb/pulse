# Pulse

Pulse is an endpoint health monitor. You register HTTP endpoints, and Pulse:

- checks them on a schedule,
- gives each one a score and a grade,
- pauses endpoints that keep failing,
- sends a webhook alert when an endpoint goes down or recovers,
- exports metrics to Prometheus and a ready-made Grafana dashboard.

> 🚧 **Work in progress.**

## Stack

Java 21 · Spring Boot · PostgreSQL · Flyway · Micrometer · Prometheus · Grafana · Testcontainers · GitHub Actions · AWS

## Run locally

### Run PostgreSQL
```bash
docker compose up -d
```
### Check if PostgreSQL is running

```bash
docker compose ps
```
### Build and run the app
```bash
./mvnw spring-boot:run
```


