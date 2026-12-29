# Independent Setup Attempt

**Project:** IT Help Desk and Service Request Workflow  
**Tester:** Utku Yüksel (not the original developer of the deployment setup)  
**Date:** 27 December 2026 (Week 6)  
**Environment:** Clean Ubuntu 22.04 machine with Docker 24.x and Docker Compose v2 installed

---

## Procedure

Utku followed the README Quick Start guide and the deployment documentation to set up the application from scratch, without assistance from Mehmet Usta (who built the deployment configuration) or Ruhi Ensar (who wrote the deployment guide).

## Steps and Results

| Step | Command / Action | Result |
|------|-----------------|--------|
| 1 | `git clone https://github.com/mehmetusta03/it-helpdesk.git` | Success |
| 2 | `cd it-helpdesk` | Success |
| 3 | `docker compose up --build` | **Failed** — PostgreSQL container exited because `POSTGRES_PASSWORD` was not set |
| 4 | Created `.env` file with `POSTGRES_PASSWORD=helpdesk123` | — |
| 5 | `docker compose up --build` (retry) | Success — both `app` and `db` containers started |
| 6 | Waited for health check | `docker compose ps` showed both containers as `healthy` after ~30 seconds |
| 7 | Opened `http://localhost:8080` in browser | Login page displayed correctly |
| 8 | Logged in with seed data credentials (`admin` / `admin123`) | Dashboard loaded with sample requests |
| 9 | Created a test request, assigned technician, changed status | Workflow completed successfully |
| 10 | Verified Kanban board shows all five status columns | All columns present including REOPENED |

## Issues Found

### Issue 1: Missing POSTGRES_PASSWORD documentation

The README Quick Start section shows `docker-compose up --build` but does not mention that a `.env` file or environment variable is required for the database password. The deployment guide explains this in detail, but someone following only the README would encounter an error.

**Improvement made:** Added a note to the README Quick Start section clarifying that a `.env` file is needed with `POSTGRES_PASSWORD`.

### Issue 2: Seed data credentials not in Quick Start

The seed data creates demo users, but their credentials were only documented in the deployment guide, not in the README.

**Improvement made:** Added default credentials to the README Quick Start section.

## Conclusion

After addressing the two documentation gaps above, the application can be started from a clean clone with three commands:
1. `git clone` the repository
2. Create a `.env` file with the database password
3. Run `docker compose up --build`

The application starts, passes health checks, and provides a functional IT Help Desk with seed data for testing.
