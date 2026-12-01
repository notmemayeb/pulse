# Milestone 3: Scoring and grades

**Goal:** every monitor gets a score from 0 to 100 and a grade from A to F, based on its recent checks.

**What you'll refresh:** pure functions, enums with behaviour, percentiles, parameterized tests, the N+1 problem.

**Read first:** [JUnit 5 parameterized tests](https://junit.org/junit5/docs/current/user-guide/#writing-tests-parameterized-tests)

## The formula

This is a starting point. Change it if you like, but write down why.

- **Window:** the last 50 checks.
- **uptime** = successful checks / all checks, from 0 to 1.
- **p95** = the 95th percentile latency of the *successful* checks.
- **latencyScore**:
  - 1 if p95 ≤ 300 ms
  - 0 if p95 ≥ 3000 ms
  - in between, scaled in a straight line
- **score** = 100 × (0.7 × uptime + 0.3 × latencyScore)

| Grade | Score |
|---|---|
| A | 90 or more |
| B | 75 or more |
| C | 50 or more |
| D | 25 or more |
| F | below 25 |
| UNKNOWN | no checks yet |

You built something like this at work for proxies. Here the design is yours, and you can explain every number in it.

---

## Step 1: Write the tests first

This is the best place in the project to practise TDD, because the logic is pure: no Spring, no database, no time. Before writing `Scorer`, write `ScorerTest` covering:

- no checks → UNKNOWN
- all checks succeed and are fast → 100, grade A
- all checks fail → score 0, grade F, and no crash even though there are no latencies to measure
- a single check
- exactly at a boundary: 300 ms, 3000 ms, a score of exactly 90
- the grade thresholds as one `@ParameterizedTest` with `@CsvSource`

Run the tests and watch them fail. Then write the code.

## Step 2: Grade and Score

- `enum Grade { A, B, C, D, F, UNKNOWN; static Grade fromScore(Double score) { ... } }`
- `record Score(Double value, Grade grade, double uptime, Long p95Ms)`. Use `null` when there's no data. Write down whether you prefer `null` or `Optional` here, and why.

## Step 3: Scorer

`Score score(List<CheckResult> recent)` is a pure function.

Percentile by the *nearest-rank* method: sort the latencies, then take `index = ceil(0.95 × n) − 1`. Check it by hand with n = 1, n = 20 and n = 50.

## Step 4: Where the score lives

You could compute the score when someone asks for it. But `GET /api/monitors` with 100 monitors would then run 100 extra queries, one per monitor: that's the **N+1 problem**.

Better: compute it in `CheckRecorder` after each check and store it on the monitor.

1. Add migration `V3__score.sql`, adding `score numeric(5,2)` and `grade text`.
2. Add a repository query for the last 50 checks of a monitor.
3. In `CheckRecorder`, after saving the result, call the `Scorer` and update the monitor.
4. Add `score` and `grade` to `MonitorResponse`.

This trade-off (storing data more than once for faster reads, at the cost of slightly more work on every write) is called *denormalization*. Note it in Design decisions.

## Done when

- [ ] `ScorerTest` passes, including the edge cases
- [ ] `GET /api/monitors` shows score and grade without extra queries per monitor. Check with `spring.jpa.show-sql: true` while you test.
- [ ] Commits, for example `test: scorer cases`, `feat: Scorer and Grade`, `feat: store score on monitor after each check`

## Interview questions

- What is the N+1 problem? How do you find it, and how do you fix it?
- Why use p95 instead of the average?
- Why keep the `Scorer` free of Spring?
