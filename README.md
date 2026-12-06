# CrisisHub — AI-Powered Disaster & Crisis Response Coordination System

A full-stack emergency coordination platform designed to streamline disaster triage, resource allocation, route optimization, predictive ML risk scoring, what-if scenario simulations, and auditable command-center operations.

> **Note:** Uses simulated/demo emergency network data by default for local testing and demonstrations.

---

## Architecture

```mermaid
flowchart LR
    U[Browser / Operator UI] --> FE[React 18 + Vite + Nginx :3000]
    FE -->|/api/*| BE[Spring Boot 3.3.5 API :8080]
    BE -->|JPA / Flyway| DB[(PostgreSQL 16 + pgvector :5432)]
    BE -->|HTTP| ML[FastAPI ML Service :8000]
    BE -->|Async SMTP| SMTP[Email 2FA OTP / Password Reset]
```

### Services
| Service | Stack | Port | Purpose |
|---|---|---|---|
| **Frontend** | React 18, React Router 6, Axios, Vite, Nginx | `3000` (Docker) / `5173` (Dev) | Command center UI, dashboards, simulation workbench, user admin |
| **Backend** | Java 21, Spring Boot 3.3.5, Spring Security, Flyway | `8080` | REST API, JWT + 2FA OTP auth, RBAC, Dijkstra routing, resource optimizer, audit trail |
| **ML Service** | Python 3.11, FastAPI, scikit-learn, joblib | `8000` | Flood risk scoring, resource demand estimation, response-time prediction |
| **Database** | PostgreSQL 16 (`pgvector/pgvector:pg16`) | `5432` | Relational state, Flyway migrations (`V1`–`V5`, `V100`–`V108`), RAG document storage |

---

## Key Features

- **Authentication, 2FA & Security**
  - JWT stateless authentication (`jjwt`), BCrypt password hashing, email-based Two-Factor Authentication (OTP verification), and forgot/reset password flows via async SMTP.
- **Role-Based Access Control (RBAC)**
  - Four roles (`ADMIN`, `RESPONSE_COORDINATOR`, `FIELD_OPERATOR`, `VIEWER`) enforced across backend `@PreAuthorize` rules and frontend navigation guards, with interactive role & account status management on the Users page.
- **Incident & Impact Zone Management**
  - Full incident lifecycle state machine, timeline tracking, photo URL support, and multi-factor affected zone priority scoring.
- **Resource, Facility & Road Network Optimization**
  - Tracks ambulances, rescue teams, medical supplies, hospitals, and shelters.
  - Road network graph with Dijkstra shortest-path routing (`NetworkController`, `RouteController`), automated draft response plan generation, plan explanations, and resource commitment upon approval.
- **What-If Disaster Simulations**
  - Perturb scenarios (e.g., blocked roads or removed resources) and compare impact metrics without mutating live operational data.
- **Machine Learning & AI RAG Assistant**
  - Dedicated FastAPI service exposing `/predict/risk`, `/predict/demand`, `/predict/response-time`, and `/models/info`, integrated alongside knowledge-base / AI assistant endpoints.
- **Immutable Audit Trail & Notifications**
  - Tracks operator actions and system events for post-incident review and compliance.

---

## Quick Start (Docker Compose)

1. **Configure environment variables**
   ```bash
   cp .env.example .env
   ```
   Edit `.env` and set at minimum:
   - `POSTGRES_PASSWORD`
   - `JWT_SECRET` (at least 32 characters)
   - `MAIL_*` / `SPRING_MAIL_*` credentials if testing live SMTP 2FA emails

2. **Build and launch all containers**
   ```bash
   docker compose up --build -d
   ```

3. **Access the application**
   - **Web UI:** http://localhost:3000
   - **Backend Health:** http://localhost:8080/actuator/health
   - **Swagger / OpenAPI Docs:** http://localhost:8080/swagger-ui.html
   - **ML Service Health:** http://localhost:8000/health

### Default Demo Accounts
Created automatically on first startup when `BOOTSTRAP_DEMO_USERS=true` in `.env` (change these before any public deployment):

| Role | Email | Password |
|---|---|---|
| `ADMIN` | `admin@crisis.local` | `Admin@12345` |
| `RESPONSE_COORDINATOR` | `coordinator@crisis.local` | `Demo@12345` |
| `FIELD_OPERATOR` | `operator@crisis.local` | `Demo@12345` |
| `VIEWER` | `viewer@crisis.local` | `Demo@12345` |

---

## Cloud Deployment (Render Blueprint)

This repository includes a [`render.yaml`](render.yaml) Blueprint to deploy all 4 components on **Render**:
- `crisishub-db` (PostgreSQL 16 with `pgvector` support)
- `crisishub-ml-service` (FastAPI Docker service)
- `crisishub-backend` (Spring Boot Docker service)
- `crisishub-frontend` (React + Vite Static Site)

### Steps to Deploy on Render
1. Open [Render Dashboard](https://dashboard.render.com) and click **New +** -> **Blueprint**.
2. Connect your GitHub account and select **`tellajeeravasavi/crisis-response-system`**.
3. Click **Apply** to provision the database, ML service, backend, and static frontend.
4. *(If Render adds a unique suffix to service URLs, e.g. `crisishub-backend-xxxx.onrender.com`)*:
   - Update `VITE_API_BASE_URL` on **`crisishub-frontend`** to your actual backend `https://...onrender.com` URL and run **Manual Deploy -> Clear build cache & deploy**.
   - Update `ML_SERVICE_URL` on **`crisishub-backend`** to your actual ML service `https://...onrender.com` URL if needed.

---

## Local Development Setup

### IntelliJ IDEA (Backend)
1. Open the `backend` folder (`backend/pom.xml`) directly as a Maven project (do not open the outer folder without linking `backend/pom.xml`).
2. Set Project SDK to **JDK 21** (`File > Project Structure`).
3. Start PostgreSQL and ML dependencies if needed:
   ```bash
   docker compose up -d postgres ml-service
   ```
4. Provide environment variables matching `.env` in your Run Configuration and run `CrisisResponseApplication`.

### Frontend (Vite Dev Server)
```bash
cd frontend
npm install
npm run dev
```
The Vite dev server runs on `http://localhost:5173` and proxies `/api` and `/actuator` requests to `http://localhost:8080`.

### ML Service (FastAPI)
```bash
cd ml-service
pip install -r requirements.txt
python training/generate_data.py
python training/train_models.py
uvicorn app.main:app --host 0.0.0.0 --port 8000
```

---

## Project Structure

```text
crisis-response-system/
├── backend/                  # Spring Boot 3.3.5 (Java 21) API & Flyway migrations
├── frontend/                 # React 18 + Vite command-center UI & Nginx config
├── ml-service/               # FastAPI + scikit-learn predictive service
├── docs/                     # Priority scoring & routing/allocation docs
├── postman/                  # Postman API test collection
├── docker-compose.yml        # Multi-container orchestration
├── .env.example              # Environment template (copy to .env)
└── README.md
```

---

## Testing & API Collection

- **Backend Integration Tests** (requires Docker running for Testcontainers PostgreSQL):
  ```bash
  cd backend
  mvn test
  ```
- **ML Service Tests:**
  ```bash
  cd ml-service
  pytest
  ```
- **Postman:** Import `postman/crisis-response.postman_collection.json` and run requests top-to-bottom (start with Login to populate the JWT token).

---

## Additional Documentation

- [Zone Priority Scoring](docs/priority-scoring.md)
- [Routing, Ranking & Allocation](docs/allocation-and-routing.md)
