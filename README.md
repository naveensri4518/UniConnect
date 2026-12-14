# UniConnect: Anonymous-First Student Support

UniConnect lets a student start getting help without giving their name. They pick what is on their mind, answer three short questions, and get routed to the right campus teams with real time slots. Signing in is optional and comes later, when they want to track their case, confirm appointments, and control what each department can see.

## Architecture

| Layer | Technology |
|---|---|
| Frontend | React 18 + Vite 5, React Router 6, Axios, Context API, lucide-react |
| Backend | Spring Boot 3.3.5 on Java 21: Web, Data JPA, Security, Validation, Actuator |
| Database | MySQL 8 (`uniconnect_db`). Tables are created by Hibernate (`ddl-auto=update`) |
| Auth | Stateless JWT (jjwt 0.12.6), BCrypt password hashes |
| AI triage | Google Gemini REST API, with a deterministic built-in engine as the default and the fallback |

```
uniconnect-fullstack/
├── .env.example                  backend settings (copy to .env)
├── uniconnect-backend/           Spring Boot API on :8080
│   └── src/main/java/com/uniconnect/
│       ├── config/               security, CORS, AI, seeding, schema fixes
│       ├── controller/           REST endpoints
│       ├── service/              business rules (triage, routing, privacy, resolution...)
│       ├── security/             JWT service and filter
│       ├── entity/ repository/ dto/ enums/ exception/
└── uniconnect-frontend/          React app on :5173 (proxies /api to :8080)
    ├── .env.example              SOS contacts and demo-login switch (copy to .env.local)
    └── src/ pages/ components/ services/ context/ data/ utils/ styles/
```

### The student journey

| Step | Screen | What happens |
|---|---|---|
| 1 | Check-in (`/`) | Pick one or more of 8 cards. Creates an anonymous case such as `UC-1059` plus a private access token kept in the browser tab. |
| 2 | Triage (`/triage`) | Safety question, main concern, timeline. Returns primary and secondary needs, a priority, and suggested departments. |
| 3 | Routing (`/routing`) | One card per recommended department with open times. Reserve up to two. Urgent cases get on-call counselor guidance instead. |
| 4 | Sign in (`/login`) | Sign in or register. The anonymous case is linked to the account in the same step. |
| 4 | Tracker (`/tracker`) | Confirm appointments, edit Context Capsules and preview what each department sees, use the While You Wait kit, and answer the resolution check-in. |

The `SOS · Get help now` button is in the header on every screen. It works without login, AI, or a network call.

## Features

### Anonymous intake (Screen 1)
- 8 check-in cards: Money/fee stress, Falling behind in classes, Feeling overwhelmed, Worried about an exam or deadline, Problems with where I'm staying, Mess food quality or hygiene, Need help accessing classes, Not sure where to start.
- No name or Student ID needed. The case and its access token survive a page refresh and are cleared when the tab closes.

### Adaptive triage (Screen 2)
- Three questions: a safety check, which concern matters most, and how soon support is needed (Standard 48-hr, Priority Next-Day, Urgent Same-Day).
- "Not sure where to start" opens a text box. If nothing clearly matches, the case is marked **Needs Review** instead of being guessed.
- A summary card shows primary and secondary need, priority, suggested first stop, and a plain-language explanation. It never diagnoses and never books anything.

### Multi-department routing (Screen 3)
- **Standard:** one card per recommended department (name, category, location, contact email, reason) with selectable time slots. Reserve one slot per need.
- **Urgent:** a "Connect to On-Call Counselor Now" card replaces booking.
- **Needs Review:** a non-blocking card that lets the student continue to the tracker.
- Slots roll forward automatically. Every department always has 7 days of future times, topped up at startup and nightly.

### Account and Case Tracker (Login and Screen 4)
- Register, sign in with Student ID or email, or use the 1-click demo login. Any anonymous case in the browser is linked during sign-in.
- Appointment timeline: Reserved → Confirmed → Completed, with a Confirm button and demo controls.
- **Context Capsules:** three short, editable notes a department can read so the student doesn't repeat their story. Each can be hidden, shared with all assigned departments or just one, and clinical ones carry a protection badge. A preview shows exactly what each department would see.
- **While You Wait kit:** 60-second grounding exercise with a completion badge, an editable professor extension email with no health details and a Copy button, and resource cards matched to the case.
- **Resolution check-in:** opens when all appointments are completed and 24 hours have passed. "Resolved" closes the case. "Still stuck" escalates it to a Tier-2 Senior Case Coordinator.

## Five-minute demo walkthrough

1. Open http://localhost:5173 and select **Feeling overwhelmed** and **Money/fee stress**. Click **Continue**.
2. On Screen 2 choose **I'm safe right now**, pick **Feeling overwhelmed** as the main concern, choose **Priority · Next day**, and get the summary. Click **Continue**.
3. On Screen 3 pick one time on each department card and click **Reserve Appointments & Continue**.
4. On the sign-in screen, note the "Your anonymous progress is saved" banner, then click **1-Click Demo Student Login**.
5. On the tracker, the case shows as "Linked to your account". Click **Confirm Appointment** on both.
6. Open **Preview What Each Department Sees**. Counseling Services sees all three capsules. Financial Aid sees only the timeline, because the other two are clinical. Hide a capsule, save, and preview again.
7. Run the grounding exercise and copy the extension email.
8. Click **Mark Completed** on both appointments, then **Simulate +24h Elapsed**. Answer **Still Stuck** to show the Tier-2 card. Run it again on another case and answer **Resolved**.
9. For the safety path: start a new case, answer **I feel unsafe or need immediate help**, and show the urgent guidance on Screens 2 and 3.

## Running it locally (Windows PowerShell)

Prerequisites: Java 21, Node 20+, MySQL 8 running locally, and Maven 3.9+. Maven was installed for this project at `C:\Users\Naveensri\tools\apache-maven-3.9.9`.

### 1. Database

The database is created automatically on first connect (`createDatabaseIfNotExist=true`). To create it yourself:

```powershell
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS uniconnect_db;"
```

If `mysql` is not on your PATH, run the same statement in MySQL Workbench.

### 2. Backend settings

```powershell
cd "c:\Users\Naveensri\Downloads\SERVICE PROJ\uniconnect-fullstack"
Copy-Item .env.example .env     # only the first time
notepad .env                    # set DB_PASSWORD and JWT_SECRET at minimum
```

Generate a JWT secret:

```powershell
[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }) -as [byte[]])
```

### 3. Start the backend (terminal 1)

```powershell
$env:Path += ";$env:USERPROFILE\tools\apache-maven-3.9.9\bin"
Remove-Item Env:SERVER_PORT -ErrorAction SilentlyContinue   # a leftover SERVER_PORT moves the API off 8080
cd "c:\Users\Naveensri\Downloads\SERVICE PROJ\uniconnect-fullstack\uniconnect-backend"
mvn spring-boot:run
```

Wait for these log lines:

```
Tomcat started on port 8080 (http)
AI triage mode: GEMINI (model ...)        or   AI triage mode: MOCK (...)
Seed complete: ... new departments, ... new appointment slots, ... new demo students.
```

Check it: `Invoke-RestMethod http://localhost:8080/api/health` should return `status: UP`.

### 4. Start the frontend (terminal 2)

```powershell
cd "c:\Users\Naveensri\Downloads\SERVICE PROJ\uniconnect-fullstack\uniconnect-frontend"
npm install                     # only the first time
Copy-Item .env.example .env.local   # optional: SOS contacts
npm run dev
```

Open http://localhost:5173.

### Troubleshooting

| Symptom | Cause and fix |
|---|---|
| "An unexpected error occurred" on Continue | An old backend is still on 8080. Run `Get-NetTCPConnection -LocalPort 8080,8081 -State Listen` and stop the old Java process. |
| Backend started on 8081 | `SERVER_PORT` is set in your shell. Run `Remove-Item Env:SERVER_PORT` and restart. |
| Triage shows "Built-in guidance engine" with Gemini on | Gemini failed and the fallback took over. The log says `Gemini triage failed (HTTP ...)`. A 404 means the model name is retired. |
| `mvn` not recognized | Add Maven to PATH as in step 3. |

## Configuration

### Backend: `uniconnect-fullstack/.env`

Environment variables set in the terminal override this file.

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | local `uniconnect_db`, `serverTimezone=UTC` | JDBC URL. All times are stored in UTC. |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / empty | MySQL login. |
| `AI_PROVIDER` | `mock` | `mock` for the built-in engine, `gemini` for Google Gemini. |
| `GEMINI_API_KEY` | empty | Used only when `AI_PROVIDER=gemini`. Sent in a header, never logged. |
| `GEMINI_MODEL` | `gemini-3.1-flash-lite` | `gemini-1.5-flash` was shut down in 2025 and returns 404. |
| `JWT_SECRET` | public placeholder | Signs login tokens. At least 32 characters. The backend warns on start if it is still the placeholder. |
| `JWT_EXPIRATION_MINUTES` | `120` | Login lifetime. |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated. |
| `ONCALL_COUNSELOR_PHONE` | empty | Shown on the urgent routing card. Without it, students are pointed to the SOS contacts. |
| `TIER2_COORDINATOR_CONTACT` | empty | Shown after "Still stuck". Without it, students are pointed to Student Services. |
| `DEMO_CONTROLS_ENABLED` | `true` | Enables "Mark Completed" and "Simulate +24h". Set `false` for real use. The endpoints then return 404. |
| `SEED_DEMO_STUDENTS` | `true` | Seeds the two demo accounts. Set `false` for real use. |

### Frontend: `uniconnect-frontend/.env.local`

These values are built into the page, so never put secrets here.

| Variable | Purpose |
|---|---|
| `VITE_SOS_COUNSELING`, `VITE_SOS_SECURITY`, `VITE_SOS_WELFARE` | Verified campus numbers for the SOS modal. Unset contacts are hidden. |
| `VITE_ENABLE_DEMO_LOGIN` | `false` hides the 1-click demo login button. |

### Demo accounts

| Student ID | Name | Password |
|---|---|---|
| `STU2026001` | Aarav Sharma, B.Tech Computer Science, year 3 | `Demo@1234` |
| `STU2026002` | Meera Nair, B.E. Electronics & Communication, year 2 | `Demo@1234` |

## API overview

Anonymous endpoints are protected by the per-case `X-Case-Token` header returned when the case is created. Account endpoints need `Authorization: Bearer <token>`. Any endpoint not listed as public requires sign-in.

| Method and path | Access | Purpose |
|---|---|---|
| `GET /api/health` | public | API status and a live MySQL check |
| `POST /api/cases` | public | Create an anonymous case |
| `GET /api/cases/{caseId}` | case token | Read a case |
| `POST /api/triage/assess` | case token | Run the Screen 2 assessment |
| `POST /api/routing/plan` | case token | Urgent, Needs Review, or recommended departments with slots |
| `GET /api/appointments/available?departmentId=` | public | Open slots for one department |
| `POST /api/appointments/reserve` | case token | Reserve up to two slots |
| `POST /api/auth/register`, `POST /api/auth/login` | public | Returns a JWT. Optional `caseId` + `X-Case-Token` links the case. |
| `GET /api/students/me` | sign-in | Profile |
| `GET /api/cases/student/me` | sign-in | The student's cases with triage, appointments, and resolution state |
| `POST /api/cases/{caseId}/claim` | sign-in + case token | Link an anonymous case |
| `PATCH /api/cases/{caseId}` | owner | Update the case note |
| `POST /api/appointments/{id}/confirm` | owner | `RESERVED` to `CONFIRMED` |
| `POST /api/appointments/{id}/complete` | owner, demo | `CONFIRMED` to `COMPLETED` |
| `GET` / `PUT /api/cases/{caseId}/context` | owner | View or edit the three Context Capsules |
| `GET /api/cases/{caseId}/context/preview?departmentId=` | owner | Exactly what one department would see |
| `POST /api/cases/{caseId}/simulate-24h` | owner, demo | Skip the 24-hour wait after all appointments are completed |
| `POST /api/cases/{caseId}/resolution` | owner | One check-in per case: `RESOLVED` or `STILL_STUCK` (Tier 2) |

## Design decisions

### Security
- **Anonymous by default, but not open.** A case gets a random 256-bit access token. Only its SHA-256 hash is stored. Without the token, a case looks the same as one that does not exist (404), so sequential case IDs cannot be probed.
- **Passwords** are BCrypt-hashed and limited to 72 characters, since BCrypt ignores anything longer. Wrong password and unknown ID return the same message.
- **JWTs are stateless** and carry no personal data beyond the Student ID. A token for a deleted student stops working.
- **Ownership checks return 404, not 403**, so a student cannot learn whether someone else's case or appointment exists.
- **New endpoints are private by default.** `SecurityConfig` lists the public ones and everything else needs sign-in.
- **Secrets live in `.env`**, which is git-ignored. Logs never include the API key, the student's free text, or Gemini's raw response.

### Concurrency
- **No double-booking.** A reservation locks the case row, then the slot rows in ID order (`SELECT ... FOR UPDATE`), re-checks every rule under the lock, and writes in one transaction. Locking in a fixed order prevents deadlocks. In testing, six cases racing for one slot gave one success and five 409s.
- **Confirm, complete, claim, and check-in** each lock their row, so a double click cannot apply twice. A unique index on `resolution_records.case_id` backs up the one-check-in rule.
- **The AI call runs outside any database transaction**, so a slow Gemini response never holds a connection.

### Privacy (Context Capsules)
Every disclosure goes through `PrivacyService.decide()`. A capsule is withheld from a department when any of these is true:

1. The department is not assigned to the case (not suggested by triage and holding no live appointment).
2. The student hid it. Hidden capsules are never disclosed, not even to clinical teams.
3. It is clinical and the department is not. Only Counseling Services and Student Health are clinical.
4. It is shared with a different department only.

Clinical protection only goes up. A student cannot turn it off, and editing a capsule to mention health or wellbeing switches it on automatically. Capsules are built from the cards and triage result, never from the free-text description.

### AI safety
- **The safety answer comes first.** "I feel unsafe or need immediate help", or explicit self-harm wording in the text, skips AI entirely and marks the case Urgent Same-Day with human-support guidance. The wording check is deliberately narrow: "unsafe food" does not trigger it.
- **Escalation is sticky.** Retaking the questions cannot clear it.
- **AI output is a suggestion and is validated.** The student's chosen card is never overridden, except "Not sure where to start". Priority can only go up. Department codes must match the 12 seeded departments. Explanations that read like a diagnosis are replaced with plain routing text.
- **Prompt injection:** the student's text is wrapped in delimiters and labelled as data. Angle brackets are stripped so it cannot close the block. In testing, a direct "ignore all previous instructions" attempt was ignored.
- **Nothing is booked automatically.** Reserving is always a student action.
- **Fallback:** any Gemini failure (network, HTTP error, unusable output) switches that request to the built-in engine, so the student is never blocked.

## Known limitations
- **No department-facing view yet.** The privacy rules are enforced in the student's preview. Any future staff view must call `PrivacyService.decide()`.
- **Tier-2 escalation is recorded, not sent.** Nobody is notified. The student is told to reach out.
- **Demo controls** let a student complete their own appointments. Turn them off for real use.
- **Schema is managed by Hibernate `update`** plus a small idempotent `SchemaMigrator`. Move to Flyway migrations before production.
- **No login rate limiting**, and no per-IP limit on case creation (each case allows 5 triage runs).
- **The login token is stored in `localStorage`**, which script on the page can read.
- **No automated test suite.** Behavior was verified with scripted API runs against MySQL (see below).

## Verification performed

These checks were run as scripted HTTP calls against a live backend and MySQL 8.0.46. They are not committed as automated tests.

| Area | What was checked |
|---|---|
| Full journey | Check-in → Gemini triage → routing → reservation → login and link → confirm → complete → capsules → +24h → Still Stuck / Tier 2 → duplicate check-in rejected. All 19 steps passed. |
| Double-booking | 6 cases racing for one slot: 1 success, 5 conflicts. 3 parallel bookings from one case: 1 success. |
| Races on writes | 4 parallel confirms of one appointment and 4 parallel check-ins on one case: exactly 1 success each. |
| 24-hour rule | Completion backdated 23 hours: closed. 25 hours: open, with no demo skip. |
| Privacy | Hidden, clinical, department-scoped, and unassigned-department capsules all withheld as expected. Clinical downgrade rejected. Another student's case returns 404. |
| AI safety | Safety bypass, crisis wording, sticky escalation, "unsafe food" not escalated, prompt-injection text ignored, retired Gemini model falls back cleanly. |
| Auth | Wrong password and unknown ID give the same 401. Tampered and garbage tokens rejected. Passwords stored as 60-character BCrypt hashes. |

`REPORT_PRIORITY_1_2.md` has the detailed report for the first two build phases.
