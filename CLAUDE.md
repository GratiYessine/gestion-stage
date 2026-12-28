# Gestion des stages: project conventions

University mini-project (IIT, Spring Boot, team of three). The rules in a parent folder's CLAUDE.md do not apply here.

## Workflow
- Build one step at a time. Show the result and wait for confirmation before the next step.
- Work on a `feature/...` branch from step 2 on; `main` changes through pull requests.
- Commit or push only when asked. Never commit `.env`, passwords or tokens.

## Code
- Java 21, Spring Boot 4.2, Maven Wrapper, base package `tn.iit.stages`.
- Identifiers and comments in English; interface, README and report in French.
- Layer rules are in `docs/architecture.md` and checked by `LayerRulesTests`. Fix the code, not the rule.
- Controllers call services only. Services return DTOs, never entities.
- Constructor injection; no field injection in application code.
- Validate input on DTOs with Jakarta Validation. Throw business exceptions from `exception`.
- Every feature comes with tests. Database tests use Testcontainers, never the development database.
- Schema changes go in a new Flyway script. Never edit one that is already on `main`.

## Commands
Database, from the project root: `docker compose up -d --wait` (port 5435).

From `backend/`:
- Tests (Docker must be running): `.\mvnw.cmd test`
- Run: `.\mvnw.cmd spring-boot:run`
