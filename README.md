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
- Backend tests: `mvn -f backend/pom.xml test`
- Frontend tests: `cd frontend && npm test`
- Frontend line coverage check (70% minimum): `cd frontend && npm run test:coverage`
