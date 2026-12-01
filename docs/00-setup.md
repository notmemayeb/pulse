# Milestone 0: Setup

**Goal:** an empty Spring Boot app that starts, connects to PostgreSQL running in Docker, and answers `/actuator/health` with `UP`.

**What you'll refresh:** Maven project layout, Spring Boot starters, auto-configuration, `application.yml`, Docker Compose.

**Read first:**
- [Spring Boot reference: Developing your first application](https://docs.spring.io/spring-boot/tutorial/first-application/index.html)
- [Auto-configuration](https://docs.spring.io/spring-boot/reference/using/auto-configuration.html)

---

## Step 1: Check your tools

```bash
java -version     # 21 or newer
mvn -v
docker version
```

Then turn off AI completion in your IDE for this project (see the rules in PLAN.md).

## Step 2: Generate the project

Go to [start.spring.io](https://start.spring.io) and choose:

| Field | Value |
|---|---|
| Project | Maven |
| Language | Java |
| Spring Boot | latest stable release (not SNAPSHOT, M or RC) |
| Group | `io.github.notmemayeb` |
| Artifact | `pulse` |
| Packaging | Jar |
| Java | 21 |

Add these dependencies, and make sure you know why each one is there:

| Dependency | Why |
|---|---|
| Spring Web | REST controllers and an embedded Tomcat |
| Validation | `@NotBlank`, `@Min` and similar annotations on request bodies |
| Spring Data JPA | Entities and repositories (Hibernate underneath) |
| PostgreSQL Driver | JDBC driver |
| Flyway Migration | Versioned SQL migrations, so the schema lives in git |
| Spring Boot Actuator | `/actuator/health` now, metrics in milestone 5 |
| Testcontainers | Real Postgres in tests (milestone 6) |

Don't add "Docker Compose Support" or Lombok. You'll start Docker yourself so you can see what happens, and writing plain Java is part of the refresher.

Download the zip and unzip it into the repo root, next to `docs/`. Then add `.DS_Store` to the generated `.gitignore`.

## Step 3: Read what you got

Spend 15 minutes on this before writing anything:

- **`pom.xml`**: the parent is `spring-boot-starter-parent`. It works like the shared Maven parent you built at work: it manages dependency versions and plugin configuration, which is why most dependencies here have no `<version>`.
- **`PulseApplication.java`**: `@SpringBootApplication` combines three annotations. Find out which three, and what each one does.
- **`mvnw`**: the Maven wrapper. It pins the Maven version for anyone who builds the project, including CI.
- **`src/test/.../PulseApplicationTests.java`**: `contextLoads()` checks that the whole app can start.

## Step 4: Start PostgreSQL with Docker Compose

Write a `compose.yaml` in the repo root with one service, `postgres`:

- the official `postgres` image, pinned to a major version (for example `postgres:17`)
- a database, user and password set through environment variables
- port 5432 published to your machine
- a named volume, so your data survives `docker compose down`

<details><summary>Hint</summary>

The structure is `services → postgres → image / environment / ports / volumes`, plus a top-level `volumes:` block that declares the named volume. The image's environment variables are listed on its Docker Hub page under "Environment Variables".
</details>

Start it with `docker compose up -d`, then check it with `docker compose ps`.

## Step 5: Configure the app

Rename `application.properties` to `application.yml` and set:

- `spring.datasource.url`, `username` and `password`, matching your compose file. The URL looks like `jdbc:postgresql://localhost:5432/<db>`.
- `spring.jpa.hibernate.ddl-auto: validate`. Flyway owns the schema. Hibernate only checks that your entities match it and never changes tables itself.
- `spring.jpa.open-in-view: false`. By default Spring keeps the database session open during the whole web request, which hides lazy-loading bugs and holds connections longer than needed. Look up the warning Spring logs about it at startup.
- `spring.threads.virtual.enabled: true`. Tomcat and `@Scheduled` will use virtual threads. This matters in milestone 2.

## Step 6: Run it

```bash
./mvnw spring-boot:run
curl localhost:8080/actuator/health      # → {"status":"UP"}
```

Read the startup log once from top to bottom. Find the lines where Flyway runs, where Hikari opens the connection pool and where Tomcat starts.

If Flyway doesn't run, check that the `pom.xml` has Spring Boot's Flyway starter and not only `flyway-core`. Newer Boot versions split auto-configuration into separate modules. Also check that `flyway-database-postgresql` is present.

`./mvnw test` passes only while the compose database is running. Milestone 6 fixes that with Testcontainers.

## Done when

- [ ] `/actuator/health` returns `UP`
- [ ] `./mvnw test` passes with the database running
- [ ] The README's "Run locally" section explains how to start it, in 3 commands at most
- [ ] Committed and pushed: `chore: bootstrap Spring Boot project with Postgres`

## Interview questions

- What does `@SpringBootApplication` do?
- How does auto-configuration decide what to configure? What is `@ConditionalOnClass`?
- Why use `ddl-auto: validate` with Flyway instead of `update`?
- What is open-in-view, and why turn it off?
