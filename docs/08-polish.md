# Milestone 8: Polish and ship v1.0.0

**Goal:** someone who opens the repo understands it in 30 seconds and can run it in 2 minutes.

Recruiters spend about 30 seconds on a repo. Engineers who interview you read the README and one or two classes. Write for both.

## Step 1: The README

Rewrite the README in this order:

1. **One sentence** saying what Pulse is, plus the CI badge.
2. **A screenshot** of the Grafana dashboard.
3. **Quick start:** `git clone …` then `docker compose up --build`, and what to open afterwards.
4. **Features:** 5–6 bullets.
5. **Architecture:** a [Mermaid](https://docs.github.com/en/get-started/writing-on-github/working-with-advanced-formatting/creating-diagrams) diagram, which GitHub renders. Include the health state machine as a second diagram.
6. **Design decisions:** the notes you've been collecting, as 6–10 bullets, each giving the choice and why. This section is what interviewers read.
7. **What I'd do next:** for example multiple instances with `SKIP LOCKED`, a transactional outbox for alerts, a status page.
8. **Deployment:** the AWS diagram and a short explanation.

## Step 2: Code tidy-up

- Remove unused code, commented-out code and leftover `System.out` calls.
- Check that package names make sense. Grouping by feature (`monitor`, `check`, `alert`) usually reads better than by layer (`controller`, `service`).
- Run all the tests once more from a clean clone.

## Step 3: Release

```bash
git tag -a v1.0.0 -m "Pulse v1.0.0"
git push origin v1.0.0
```

Then create a GitHub Release from the tag, with 3–4 lines of notes.

## Step 4: Show it

- **GitHub:** pin `pulse` on your profile, and add a line about it to your profile README.
- **CV:** add it to Projects, above callesVivas, with a one-line description and the stack.
- **Portfolio:** add a card to "Other projects".
- **LinkedIn:** add it under Projects and in the Featured section.

## Done when

- [ ] A friend can run it from the README without asking you anything
- [ ] v1.0.0 is tagged and released
- [ ] It's on your CV, portfolio, GitHub profile and LinkedIn
