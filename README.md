# EduSynapse AI: Milestone 2 (50%)

*Intelligent Education. Connected Institutions. Autonomous Decisions.*

Milestone 1 delivered the core platform (branches, students, faculty, courses, attendance, dashboard, role-based portals).
**Milestone 2 adds academic monitoring, resource and admissions management, and the first agentic AI layer:** a Python
LangGraph orchestrator with two specialised agents, and an approval workflow where an administrator decides what the AI proposes.

## Verification status (read first)
| Part | What was verified | Not verified |
|---|---|---|
| AI agent logic (`ai-service/app/core`) | 25 unit tests pass; run against the sample data and produce 8 student alerts + 5 coordination recommendations | |
| Orchestrator (sequential path), Gemini explainer (mocked) | unit tests pass | The real LangGraph graph, FastAPI app, MySQL data tools and live Gemini calls were **never run** (no network/packages where this was built) |
| Spring Boot backend (86 Java files) | javac **syntax** check only | Compilation against Spring/Lombok, startup, every endpoint |
| React frontend (all files) | esbuild syntax check only | `npm install`, build, rendering |
| SQL | Sample data checked by script | Not executed on MySQL |

Expect to fix a few small errors on first run. Send the exact error text and it can be corrected quickly.

## What is new in Milestone 2
* **Assessments:** record marks per student; used by the Student Success Guardian.
* **Resources:** classrooms, labs, projectors, computers per branch, with utilisation.
* **Admissions:** applications per branch/course with status pipeline (history for the future Forecast Agent).
* **AI service (Python, FastAPI + LangGraph):** an **orchestrator** runs two agents against read-only data tools:
  * **Student Success Guardian:** risk score from attendance level, assessment scores and worsening trends; raises *early warnings* and *academic support* recommendations with the evidence behind each.
  * **Branch Coordinator:** compares students-per-faculty and resource availability across branches; proposes faculty sharing, equipment transfers (executable) and capacity-pressure advisories.
  * **Gemini (optional):** rewrites each finding as a short plain-English explanation. It receives aggregated facts only (no names). Without a key, built-in text is used.
* **AI Center (admin only):** run agents, review each recommendation with its evidence, **approve or reject** (with a note), see agent activity and decision history. Approving an equipment transfer updates both branches' resource records; advisory items just record the decision. The AI never writes to the database itself.
* **Safeguards:** AI output is validated before storing; duplicate recommendations are suppressed for 7 days; a transfer is re-validated at approval time (source must keep a 30% reserve).

## Structure
```
edusynapse-ai/
├── ai-service/   Python: FastAPI app, LangGraph orchestrator, agents (app/core), DB tools, Gemini explainer, tests
├── backend/      Spring Boot (controller / service / repository / entity / dto / config / security / exception / util)
├── frontend/     React app
└── database/     schema.sql, sample_data.sql, milestone2_upgrade.sql, generate_sample_data.py
```
Architecture: React → Spring Boot (owns all writes, security, approvals) → MySQL; Spring Boot ⇄ Python AI service (propose-only, reads MySQL with a read-only user).

## Prerequisites
Node 18+, JDK 17+, Maven 3.9+, MySQL 8, **Python 3.10+**.

## 1. Database
Fresh install:
```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/sample_data.sql      # DEV ONLY: wipes and reloads sample rows
```
Already running Milestone 1? Upgrade (drops the 4 empty placeholder tables and recreates them), then reload sample data:
```bash
mysql -u root -p < database/milestone2_upgrade.sql
mysql -u root -p < database/sample_data.sql
```
Create a **read-only** MySQL user for the AI service:
```sql
CREATE USER 'edusynapse_ai'@'localhost' IDENTIFIED BY 'choose-a-password';
GRANT SELECT ON edusynapse_db.* TO 'edusynapse_ai'@'localhost';
```

## 2. AI service (port 8000)
```bash
cd ai-service
python -m venv .venv
.venv\Scripts\Activate.ps1            # Windows PowerShell   (macOS/Linux: source .venv/bin/activate)
pip install -r requirements.txt
$env:AI_SERVICE_API_KEY = "a-long-random-secret-at-least-16-chars"   # Windows; use export on macOS/Linux
$env:AI_DB_USER = "edusynapse_ai"
$env:AI_DB_PASSWORD = "choose-a-password"
$env:GEMINI_API_KEY = "optional-key"   # optional
uvicorn app.main:app --port 8000
```
Check `http://localhost:8000/health`: it reports `"orchestrator": "langgraph"` when LangGraph is installed.
Run the tests (no extra packages needed): `python -m unittest discover -s tests`

## 3. Backend (port 8080)
```bash
cd backend
$env:DB_PASSWORD = "your-mysql-root-password"
$env:EDUSYNAPSE_JWT_SECRET = "a-long-random-secret-at-least-32-characters"
$env:EDUSYNAPSE_AI_API_KEY = "the same value as AI_SERVICE_API_KEY"
mvn spring-boot:run
```
Do **not** set `EDUSYNAPSE_DEMO_OPEN_LOGIN` (it makes every login an admin).

## 4. Frontend (port 5173)
```bash
cd frontend
npm install
npm run dev
```

## Logins (password `demo123` for all)
| Email | Role | Pages |
|---|---|---|
| admin@edusynapse.ai | ADMIN | everything, all branches, **AI Center** |
| manager@edusynapse.ai | BRANCH_MANAGER | own branch: Branch Dashboard, Students, Faculty, Attendance, Assessments, Resources, Admissions |
| faculty@edusynapse.ai | FACULTY | own branch: Attendance, Assessments |

## Try the AI flow
1. Sign in as admin → **AI Center** → **Run analysis**.
2. Review the cards: e.g. *Chennai is overloaded, share a faculty member from Coimbatore*; *Move 10 Desktop Computers from Coimbatore to Chennai*; *STU… academic support recommended*.
3. **Approve & execute** the transfer, then open **Resources** and see both branches' quantities change. Reject another one with a note and see it in the decision history.

## API additions (Base `http://localhost:8080/api`, Bearer token)
| Endpoint | Purpose | Who |
|---|---|---|
| `GET/POST /assessments`, `GET/PUT/DELETE /assessments/{id}` (`?q&studentId&branchId&type`) | assessment marks (course defaults to the student's active course; score ≤ max) | read: any (own branch); write: ADMIN, BRANCH_MANAGER, FACULTY |
| `GET/POST /resources`, `GET/PUT/DELETE /resources/{id}` (`?q&branchId&type`) | branch resources (available ≤ total; unique per branch/type/name) | read & write: ADMIN, BRANCH_MANAGER |
| `GET/POST /admissions`, `GET/PUT/DELETE /admissions/{id}` (`?q&branchId&courseId&status`) | applications | ADMIN, BRANCH_MANAGER |
| `POST /ai/run` `{agents?:[...]}` | run the agents via the AI service and store proposals (503 with a clear message if the service is down) | ADMIN |
| `GET /ai/recommendations` (`?status&agent&type`), `GET /ai/recommendations/{id}` | list/view | ADMIN |
| `POST /ai/recommendations/{id}/approve` · `/reject` `{note?}` | decide; 409 if already decided or a transfer is no longer valid | ADMIN |
| `GET /ai/overview`, `GET /ai/activities` | counts, last run, agent activity feed | ADMIN |

Milestone 1 endpoints are unchanged. Errors use `{timestamp,status,error,message,path,fieldErrors?}`.

## Security notes
JWT + BCrypt, server-enforced roles, branch-level data isolation (manager/faculty see only their branch), `/api/ai/**` admin-only, AI service protected by a shared API key (constant-time compare) and a read-only DB user, AI output validated before storage, privacy-minimised Gemini prompts. **Still not production-ready:** demo password default (`demo123`), token in `sessionStorage`, no login rate limiting, no HTTPS, no automated backend/frontend tests, shared-key service auth.

## Progress against the plan
Done (Milestones 1–2): authentication and roles, branch/student/faculty/course/attendance management, assessments, resources, admissions, central orchestrator + 2 agents, recommendation and approval system, AI activity dashboard.
Remaining (Milestones 3–4): Forecast Agent (admission/demand prediction), Educational Digital Twin and what-if simulation, Self-Learning Branch Intelligence, Predictive Institution Guardian, notifications and branch performance reports, user-account administration UI, tests, hardening.
