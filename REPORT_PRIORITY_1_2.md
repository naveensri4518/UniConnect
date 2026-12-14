# UniConnect: Priority 1 and 2 Report

Date: December 14, 2026
Project folder: `c:\Users\Naveensri\Downloads\SERVICE PROJ\uniconnect-fullstack\`

## 1. Status

| Area | Status | How it was checked |
|---|---|---|
| Priority 1: backend, health endpoint, MySQL connection | Done | You ran it in the browser. I called `/api/health` and got `UP` on MySQL 8.0.46, database `uniconnect_db`. |
| Priority 1: frontend shell, Screen 1 layout, SOS modal | Done | You verified it in the browser. |
| Priority 2: entities, repositories, DTOs | Done | Compiles. Tables created on startup. |
| Priority 2: seeding of 12 departments and slots | Done | Log showed 12 departments and 72 slots on first run, then 0 and 0 on restarts. |
| Priority 2: `POST /api/cases`, `GET /api/cases/{caseId}` | Done | Seven API checks passed on a test instance. You confirmed the flow works on port 8080. |
| Priority 2: Screen 1 to Screen 2 flow | Done | You confirmed it works. |
| Automated tests | Not written | Not requested. |

## 2. What was built

### Backend (`uniconnect-backend`, Java 21, Spring Boot 3.3.5)

**Priority 1**
- `pom.xml` with Web, JPA, Security, Validation, Actuator, MySQL Connector/J, Lombok.
- `application.yml` reads `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `AI_PROVIDER`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `JWT_SECRET` from environment variables or `../.env`.
- `SecurityConfig` (stateless, BCrypt encoder bean), `CorsConfig`, `GlobalExceptionHandler`.
- `GET /api/health` opens a real MySQL connection and returns 200 or 503.

**Priority 2**
- Entities: `Department`, `StudentCase` (table `cases`), `AppointmentSlot`, `Student`.
- Extra table `case_selected_needs`, which stores every selected card in order.
- Enums: `IssueNeed` (the 8 cards), `PriorityBadge`, `ResolutionStatus`, `SlotStatus`.
- Repositories: `DepartmentRepository`, `CaseRepository`, `AppointmentSlotRepository`, `StudentRepository`.
- DTOs: `CreateCaseRequest`, `CaseResponse`, `CaseCreatedResponse`.
- `CaseService`: validates card ids, creates an anonymous case, assigns `UC-1001`, `UC-1002`, and so on from the row id, and returns an access token.
- `CaseController`: `POST /api/cases` and `GET /api/cases/{caseId}`.
- `DataSeeder` (`ApplicationRunner`): inserts the 12 departments and 6 slots each (2 per day for 3 days). Skips anything that already exists.
- `ResourceNotFoundException`, mapped to HTTP 404.

### Frontend (`uniconnect-frontend`, React and Vite)

**Priority 1**
- Design system in `styles/index.css`, `Header`, `SOSButton` (modal), `ProgressIndicator`, `CaseContext`, `services/api.js`, `services/healthService.js`.
- Screen 1 with hero, 8 check-in cards, and a live health indicator.
- Vite proxies `/api` to `http://localhost:8080`.

**Priority 2**
- `data/issueNeeds.js`: the 8 cards, ids matching the backend enum.
- `CaseContext`: stores the case id and access token in `sessionStorage`.
- `services/caseService.js`: `createCase` and `getCase`.
- Screen 1: Continue button (disabled until a card is selected). It calls `POST /api/cases`, saves the case, and goes to `/triage`.
- `Screen2Triage.jsx`: placeholder that reads the case back from the API. It redirects to Screen 1 if no case is saved.

## 3. Design decisions

- **Access token on cases.** Anonymous cases get a random 256-bit token. Only its SHA-256 hash is stored. Reading a case needs the `X-Case-Token` header, so guessing sequential ids like `UC-1002` does not expose data. A missing case and a wrong token both return 404.
- **Case ids.** The id is created after insert, as `UC-` plus (1000 + row id). This avoids duplicate ids under concurrent requests.
- **Schema management.** `ddl-auto` defaults to `update` for local development. Switch to Flyway migrations before production.
- **Seeding.** Idempotent per department code. Slots are added only to a department that has none.

## 4. Test results

Run against a second backend instance on port 8081, then confirmed by you on 8080:

| Check | Result |
|---|---|
| Create case with 2 cards | `UC-1001`, 201 |
| Read with token | Case returned |
| Read without token | 404 |
| Read with wrong token | 404 |
| Empty card list | 400 |
| Unknown card id | 400 |
| Second case | `UC-1002` |
| Restart: case still there | Yes |
| Restart: seed duplicates | None (0 new rows) |

## 5. Problems and fixes during the session

1. **Existing files overwritten.** `uniconnect-fullstack` already existed with source files. Priority 1 was written into it without reading them first. You chose to keep this folder as the working copy. The original files could not be found in the editor's local history.
2. **Maven missing.** Winget had no Maven package. Maven 3.9.9 was extracted to `C:\Users\Naveensri\tools\apache-maven-3.9.9`. It is only on your PATH in sessions where you added it.
3. **Old backend on port 8080.** The first Continue click returned "An unexpected error occurred." The old process (without `/api/cases`) was still on 8080. The new build was on 8081 because `SERVER_PORT` was set in your shell. Stopping both and starting one backend on 8080 fixed it.
4. **Typos fixed.** A misspelled Hibernate dialect and a stray `.gitkeep`.

## 6. Open items

- **Test data in your database.** `UC-1001` and `UC-1002` were created by my tests, not by you. You may want to delete them, or keep them as sample data.
- **Error mapping.** An unknown route returns a generic 500 ("An unexpected error occurred") instead of 404.
- **SOS contacts are placeholders.** Replace them with verified campus numbers before real use.
- **Slots expire.** They cover only the three days after first startup. A rolling slot job is not built.
- **AI provider.** `AI_PROVIDER=mock` is only a config value. `GeminiService`, `GeminiConfig`, and the mock provider are not written.
- **Auth.** No JWT library, login, or demo student login yet. The default Spring-generated password appears in the log and has no effect because all endpoints are open.
- **`npm audit`** reports 4 dev-tooling vulnerabilities. A forced fix was not run.
- **Kironomics.** The existing setup was left unchanged. It was not verified that new prompts and tool calls are being counted.
- **Not yet built from the spec:** `AuthController`, `StudentController`, `TriageController`, `RoutingController`, `AppointmentController`, `ContextController`, `ResolutionController`, the matching services and entities (`Appointment`, `ContextBullet`, `TriageRecord`, `ResolutionRecord`), Screens 3 and 4, Login, and the remaining components (`IssueCard`, `AppointmentCard`, `ContextCapsule`).

## 7. Run commands

```powershell
# Backend (terminal 1). Make sure SERVER_PORT is not set.
$env:Path += ";$env:USERPROFILE\tools\apache-maven-3.9.9\bin"
cd "c:\Users\Naveensri\Downloads\SERVICE PROJ\uniconnect-fullstack\uniconnect-backend"
mvn spring-boot:run

# Frontend (terminal 2)
cd "c:\Users\Naveensri\Downloads\SERVICE PROJ\uniconnect-fullstack\uniconnect-frontend"
npm run dev
```

Open http://localhost:5173.

## 8. Next step

Priority 3 (AI triage): `TriageRecord`, `GeminiService` with the mock provider, `TriageController`, and Screen 2 questions.
