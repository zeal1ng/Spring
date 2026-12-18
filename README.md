# ToDo Manager

## Stack
- Backend: Java 21, Spring Boot 3, PostgreSQL, JWT auth, OpenAPI (Swagger)
- Frontend: React + TypeScript + Vite SPA

## Backend
1. Create PostgreSQL DB `todo_manager` (or set env vars).
2. Configure env (optional): `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`.
3. Run:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
API: `http://localhost:8080`  
Swagger: `http://localhost:8080/swagger-ui.html`

## Frontend
```bash
cd frontend
npm install
npm run dev
```
App: `http://localhost:5173`

API base URL can be overridden with `VITE_API_URL`.

## Tests
- Backend unit, web, repository, and PostgreSQL API integration tests: `mvn -f backend/pom.xml test` (Docker is required for Testcontainers).
- Frontend tests: `cd frontend && npm test`.
- Frontend line coverage check (70% minimum): `cd frontend && npm run test:coverage`.
- End-to-end tests against the Docker Compose app: run `docker compose -p spring-e2e -f docker-compose.yml -f docker-compose.e2e.yml up --build -d --wait`, seed two test users as in `.github/workflows/ci.yml`, install the browser with `cd frontend && npx playwright install chromium`, then run `npm run e2e`. Stop the isolated stack with `docker compose -p spring-e2e -f docker-compose.yml -f docker-compose.e2e.yml down -v`.

The current application supports users, categories, and tasks; project membership, comments, public registration, and refresh tokens are not implemented, so those workflows are not covered by the current integration/E2E tests.
