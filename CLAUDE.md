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
- React interface in `frontend/` (React 19, TypeScript, Vite). Every call goes through `src/api/client.ts`. A change in a page is made in both interfaces, Thymeleaf and React.
- Every feature comes with tests. Database tests use Testcontainers, never the development database.
- Schema changes go in a new Flyway script. Never edit one that is already on `main`.
- After a change in a Java class, run `node docs/uml/source/build.mjs` from the project root: the diagrams in `docs/uml` are drawn from the code. Never edit the `.svg` files by hand.

## Commands
From the project root:
- Database only, to work on the code: `docker compose up -d --wait db` (port 5435)
- Whole application: `docker compose build`, then `docker compose up -d --wait` (Thymeleaf and API on 8080, React on 8081)

From `backend/`:
- Tests (Docker must be running): `.\mvnw.cmd test`
- Run: `.\mvnw.cmd spring-boot:run`

From `frontend/` (Node 22):
- Checks: `npm run check` and `npm test`
- Run: `npm run dev` (port 5174, needs the backend on 8080)
