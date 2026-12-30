# Deployment Guide

**Version:** 1.0 (final, 28 December 2026) · **Jira:** KAN-30 · **Prepared by:** Ruhi Ensar Baştopçu

This document explains how to set up, update, back up, and monitor the application in both development and production environments.

| What do you want to do? | Section |
|---|---|
| Try the application on my computer | [2](#2-quick-start) |
| Deploy to a server | [3](#3-production-deployment-automated-script), then [the checklist in section 15](#15-go-live-checklist) |
| Change settings or email | [4](#4-environment-variables) |
| Take a backup or restore | [12](#12-backup-and-restore) |
| Upgrade to a new version or roll back | [13](#13-upgrade-and-rollback) |
| Add a domain name and HTTPS | [14](#14-https-and-domain-name) |
| Troubleshoot an issue | [9](#9-troubleshooting) |

## 1. Requirements
- Docker and Docker Compose **v2.24 or later** (Docker Desktop or Docker Engine + Compose plugin on Linux).
  Check the version with `docker compose version`.
- Available ports: **8080** (application) and **5432** (PostgreSQL) in development.
  In production settings (section 3), the PostgreSQL port is not exposed externally.
- For the deploy script: `bash` on Linux/macOS, PowerShell 5.1+ on Windows (included with Windows), and `git`.

## 2. Quick Start

```bash
git clone https://github.com/mehmetusta03/it-helpdesk.git
cd it-helpdesk

# (Optional) set your own passwords
cp .env.example .env
# Edit the .env file

docker compose up --build
```

The application opens at `http://localhost:8080`. The first build may take several minutes to download
dependencies; subsequent builds are faster thanks to Docker layer caching.

If you don't create a `.env` file, the default (development) values in `docker-compose.yml` are used.

This command is for **development**: demo users are loaded and the PostgreSQL port is exposed.
For server deployment, use the deploy script in section 3.

## 3. Production Deployment (Automated Script)

Production setup is done with a single command. The script pulls the latest code, builds the image,
starts containers with production settings, and waits until the application is healthy.

```bash
# First-time setup (once):
cp .env.example .env              # Windows: Copy-Item .env.example .env
# In .env, change at least POSTGRES_PASSWORD to a strong password.

# Linux / macOS / Git Bash
./scripts/deploy.sh

# Windows (PowerShell)
.\scripts\deploy.ps1
```

For subsequent updates, simply run the same command again. Data persists in the `pgdata` volume
and is not deleted; new migrations are applied automatically when the application starts.

### Script Steps
1. **Pre-checks:** Verifies that `docker`, `docker compose`, and the Docker service are running; that the
   `.env` file exists; and that `POSTGRES_PASSWORD` is not empty or set to a default value (`change-me`, `helpdesk_pass`).
2. **`git pull --ff-only`:** Pulls the latest code. If there are local changes or diverged history, the script
   stops (it does not silently merge code on the server).
3. **Build:** `docker compose build`
4. **Start:** `docker compose up -d --remove-orphans --wait`. Containers start in the background, and the
   script waits for both the database and application health checks.
5. **Result:** On success, container status and address are printed, and old untagged images are cleaned up
   (`docker image prune -f`). If the timeout expires, the last 100 log lines of the application are shown,
   and the script exits with **error code 1** (allowing error capture when called from CI or another script).

### Options

| Bash (`deploy.sh`) | PowerShell (`deploy.ps1`) | Description |
|---|---|---|
| `--skip-pull` | `-SkipPull` | Deploy with existing code without running `git pull` |
| `--timeout 300` | `-Timeout 300` | Maximum wait time for health check (seconds, default 180). In Bash, the `DEPLOY_TIMEOUT` environment variable can also be used |
| `--dev` | `-Dev` | Run with development settings, without `docker-compose.prod.yml` |
| `--help` | `Get-Help .\scripts\deploy.ps1` | Show usage information |

If you get the error `running scripts is disabled on this system` on Windows:
`powershell -ExecutionPolicy Bypass -File .\scripts\deploy.ps1`

### Production Settings (`docker-compose.prod.yml`)
The script applies the `docker-compose.prod.yml` file on top of `docker-compose.yml`. To run manually:

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build --wait
```

| Setting | Development (`docker-compose.yml`) | Production (`+ docker-compose.prod.yml`) |
|---|---|---|
| PostgreSQL port | `5432` exposed | Not exposed; only the app container can access it |
| `POSTGRES_PASSWORD` | `helpdesk_pass` if not set | **Required**; compose won't start without it in `.env` |
| Demo users (`db/seed`) | Loaded | **Not loaded** (`FLYWAY_LOCATIONS=classpath:db/migration`, value in `.env` is ignored) |
| Restart policy | None | `restart: unless-stopped` (auto-restart after crash or server reboot) |
| Application port | `8080` | `APP_PORT` (default `8080`) |
| Thymeleaf template cache | Off | On |
| Swagger UI / OpenAPI docs | On (requires login) | Off |
| Log size | Unlimited | Max 3 × 10 MB per container |

Since there are no demo users in production, set the first manager in `.env` before the first start:

```bash
HELPDESK_ADMIN_USERNAME=choose-a-name
HELPDESK_ADMIN_PASSWORD=choose-a-password   # at least 8 characters
```

The account is created at startup only if no manager exists. A password that is too short stops the start with an error.
After the first sign-in, change the password on the profile page and remove both values from `.env`.
Everyone else registers on `/register` as EMPLOYEE, and a manager gives the technician or manager role on `/manager/users`.

> **Do not carry a development database to production.** Production settings only *skip adding* demo users;
> they don't delete existing ones: if the same `pgdata` volume was previously used with development settings,
> `zeynep.kaya` (MANAGER) can still log in to production with `password123`. Also, due to the `V1_1` record,
> when a new migration like `V2` is added later, the application won't start (`Detected applied migration not resolved locally: 1.1`).
> Start production with an empty volume. If you don't need the existing data: `docker compose down -v`.

## 4. Environment Variables

All variables are read from the `.env` file (example: `.env.example`).

| Variable | Default | Description |
|---|---|---|
| `POSTGRES_DB` | `ithelpdesk` | Database name |
| `POSTGRES_USER` | `helpdesk_user` | Database user |
| `POSTGRES_PASSWORD` | `helpdesk_pass` | Database password (**must be changed in production**) |
| `HELPDESK_ADMIN_USERNAME`, `HELPDESK_ADMIN_PASSWORD` | (empty) | First manager, created at startup if no manager exists |
| `FLYWAY_LOCATIONS` | `classpath:db/migration,classpath:db/seed` | Flyway migration folders. To disable demo users: `classpath:db/migration`. Always `classpath:db/migration` in production |
| `API_DOCS_ENABLED` | `true` | Swagger UI (`/swagger-ui.html`) and OpenAPI docs (`/v3/api-docs`). Always `false` in production |
| `LOG_LEVEL` | `INFO` | Application log level (`DEBUG`, `INFO`, `WARN`, `ERROR`) |
| `HELPDESK_MAX_REQUESTS` | `100` | Requests per minute and address |
| `HELPDESK_LOGIN_ATTEMPTS` | `10` | Sign-in attempts per minute and address |
| `HELPDESK_TRUSTED_PROXIES` | (empty) | Addresses or networks (CIDR, comma separated) whose `X-Forwarded-For` header is trusted |
| `HELPDESK_TIMEZONE` | `Europe/Istanbul` | Time zone in which dates are saved and shown. Do not change it on a system with data: existing dates are not converted |
| `COMPOSE_PROFILES` | (empty) | Set to `monitoring` to also start Prometheus and Grafana (section 11) |
| `GRAFANA_ADMIN_PASSWORD` | `admin` | Initial password for the Grafana `admin` user |
| `APP_PORT` | `8080` | Production only: the port the application is published on. If set to `127.0.0.1:8080`, the application is accessible only from the server itself (section 14) |

Compose passes `POSTGRES_*` values to the application as `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
and `SPRING_DATASOURCE_PASSWORD`; you don't need to define these separately. A variable written in `.env`
but not referenced in the compose file won't reach the application.

### Changing the Database Password
`POSTGRES_PASSWORD` is only used when the volume is first created. Simply changing it in `.env` afterward is not enough;
first change the password in the database:

```bash
docker compose exec db psql -U helpdesk_user -d ithelpdesk -c "ALTER USER helpdesk_user PASSWORD 'new-password'"
# Update POSTGRES_PASSWORD in .env to the same value, then:
./scripts/deploy.sh --skip-pull
```

### Email Notifications (Optional)
Email sending is disabled by default. To enable it, set the following in the `.env` file and
re-run the deploy script (details: `README.md` > "Email notifications").

| Variable | Default | Description |
|---|---|---|
| `HELPDESK_MAIL_ENABLED` | `false` | When `true`, notifications are also sent via email |
| `HELPDESK_MAIL_FROM` | (empty) | Sender address. **Required** when `HELPDESK_MAIL_ENABLED=true`; if empty, the application won't start |
| `SPRING_MAIL_HOST` | `localhost` | SMTP server |
| `SPRING_MAIL_PORT` | `587` | SMTP port |
| `SPRING_MAIL_USERNAME` | (empty) | SMTP username |
| `SPRING_MAIL_PASSWORD` | (empty) | SMTP password / app password (**do not write anywhere other than `.env`**) |
| `SMTP_AUTH` | `true` | SMTP authentication |
| `SMTP_STARTTLS` | `true` | Enables and enforces STARTTLS. Set to `false` for a test server without encryption |

SMTP connection, read, and write timeouts are 5 seconds (`application.properties`). An SMTP error
does not stop the application; in-app notifications are still created.

## 5. Docker Image
The `Dockerfile` has two stages:
1. **build:** Dependencies are downloaded (separate layer) and the jar is compiled in a Maven image.
2. **runtime:** The jar runs with a non-root user in a lightweight JRE-only image.

The container health check queries `http://localhost:8081/actuator/health/readiness` (defined in both `Dockerfile`
and `docker-compose.yml`). If the database connection drops, the container becomes `unhealthy` (section 11).
The container becomes `healthy` once the application starts; this can be seen with `docker compose ps`.
The application won't start until PostgreSQL is ready (`depends_on` + `pg_isready` check).

## 6. Database and Migrations (Flyway)

The schema is managed through versioned migrations with **Flyway**. On every startup, the application
applies pending migrations in order, then Hibernate validates that entities match the schema
(`spring.jpa.hibernate.ddl-auto=validate`). Hibernate no longer modifies the schema itself; if there's a
mismatch, the application won't start and logs the error.

### Directories

| Directory | Content | When it runs |
|---|---|---|
| `src/main/resources/db/migration` | Schema migrations (`V1__baseline_schema.sql`, ...) | In all environments (including tests) |
| `src/main/resources/db/seed` | Demo users (`V1_1__seed_demo_users.sql`) | Only when `FLYWAY_LOCATIONS` includes this directory |

Applied migrations are recorded in the `flyway_schema_history` table in the database:

```bash
docker compose exec db psql -U helpdesk_user -d ithelpdesk \
  -c "select version, description, success from flyway_schema_history order by installed_rank"
```

### Demo Users
With the default setting (`FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/seed`), the following users
are added, all with the password **`password123`**:

| Username | Role |
|---|---|
| `ahmet.yilmaz` | EMPLOYEE |
| `elif.demir` | TECHNICIAN |
| `can.ozturk` | TECHNICIAN |
| `zeynep.kaya` | MANAGER |

The old `data.sql` has been removed: it never worked on PostgreSQL and its BCrypt hash didn't match `password123`.
The hash in the new seed file has been verified. If the same username already exists, the row is skipped.

Production settings (`docker-compose.prod.yml`) automatically disable demo users. To disable without
using production settings, add `FLYWAY_LOCATIONS=classpath:db/migration` to the `.env` file.

### Existing (Pre-Flyway) Databases
In a database created before Flyway with `ddl-auto=update`, the tables already exist.
Thanks to `spring.flyway.baseline-on-migrate=true` and `baseline-version=1`, Flyway marks this
database as V1, skips V1, and continues from subsequent migrations (e.g. demo users).
No data is lost; no additional steps are required. To start fresh, use `docker compose down -v`.

### Adding a New Migration (Team Rule)
1. When you make a change to an entity (new field, new table, new enum value), add a new file under
   `db/migration` **in the same commit**: `V2__add_xxx_column.sql`, `V3__...` with an incrementing version.
2. **Never modify an applied migration file**: Flyway will produce a checksum error and the application won't start.
   If a fix is needed, write a new migration.
3. Write SQL that works on both PostgreSQL and H2 (tests run the same migrations on H2).
   If `mvn -B clean verify` passes, the migration has been validated on H2.
4. Enum columns have `CHECK` constraints (e.g. `users_role_check`). If you add a new value to an enum,
   update the constraint as well:
   ```sql
   ALTER TABLE service_requests DROP CONSTRAINT service_requests_status_check;
   ALTER TABLE service_requests ADD CONSTRAINT service_requests_status_check
       CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'REOPENED', 'NEW_VALUE'));
   ```

### Resetting Data
Data is stored in the `pgdata` Docker volume. The following command **permanently deletes all data**; take a
backup (section 12) before using in production:
```bash
docker compose down -v
```
On the next startup, Flyway recreates the schema (and demo users in development settings) from scratch.

## 7. Running Locally (Without Docker)
PostgreSQL must be running on `localhost:5432` with the credentials in `application.properties`:

```bash
mvn spring-boot:run
```

Tests run with the H2 database. The test profile sets up the schema using the same Flyway migrations
(excluding demo users), so each test run also validates the migrations:

```bash
mvn -B clean verify
```

## 8. CI
GitHub Actions (`.github/workflows/ci.yml`) runs three jobs on every push to the `main` and `develop` branches
and on every PR to `main`:

| Job | What it does |
|---|---|
| Build, Test & Coverage | Runs `mvn -B clean verify` with JDK 17; writes test and coverage summaries to the job page; uploads JaCoCo report, test reports, and JAR as artifacts retained for 14 days |
| Docker Image Build Check | Builds the Docker image if tests pass. The image is not pushed to any registry |
| Smoke Test (Docker Compose) | Starts the application with PostgreSQL, then runs the request lifecycle (`scripts/smoke/lifecycle.py`) and the browser tests (`ui-tests/`) in Chromium, Firefox and mobile Chrome. WebKit is run manually. On a PR, the version on the target branch first fills the database, so the update with existing data is tested too |

CI does not automatically deploy to a server. New versions are deployed by running the deploy script on the server (section 13).

### Security Scanning
A separate workflow (`.github/workflows/security.yml`) runs on the same pushes and PRs, and also every Monday at 06:00 (TRT):

| Job | What it scans | On findings |
|---|---|---|
| Secret Scan (Gitleaks) | Entire git history for passwords, tokens, and keys | Job fails |
| Code Scan (CodeQL) | Java source code | Results written to Security > Code scanning tab |
| Dependency & Image Scan (Trivy) | Dockerfile settings, Docker image, and Maven dependencies in the JAR (HIGH/CRITICAL) | Job fails on Dockerfile issues and on every CRITICAL vulnerability that is not listed with a reason in `.trivyignore.yaml`; the job summary and Security tab show all findings |

If Gitleaks finds a value, deleting it from the file is not enough — it remains in history: first revoke and rotate that password or token.

## 9. Troubleshooting

| Symptom | Possible cause | Solution |
|---|---|---|
| `port is already allocated` | 8080 or 5432 is in use by another process | Stop that process or change the port mapping in `docker-compose.yml` |
| `password authentication failed for user` | Volume was previously created with a different password | Sync the database password with the one in `.env` (section 4, "Changing the Database Password"). If data is not needed: `docker compose down -v` |
| Cannot download dependencies during build | Internet / proxy issue | Check connectivity and try `docker compose build --no-cache` |
| Cannot log in | Database is empty, no users | In development, try with demo users (`password123`); in production there are no demo users, create one from `/register`. Check `docker compose logs app` for errors |
| `429 - Too Many Requests` | More than 100 requests per minute from the same IP (CSS and JS files are also counted) | Wait one minute. The limit is hardcoded in `RateLimitFilter` and cannot be changed via environment variables |
| `Detected applied migration not resolved locally: 1.1` | Development database is being used with production settings and a new migration has been added | Set up production with an empty volume (section 3) |
| `Schema-validation: missing column/table` | Entity changed but no migration was added | Add a new `V<n>__...sql` file under `db/migration` (section 6) |
| `Validate failed: Migration checksum mismatch` | An applied migration file has been modified | Revert the file to its original state; write the change as a new migration |
| Deploy script says `POSTGRES_PASSWORD ... is at default value` | `.env` was copied from the example without changing the password | Set a strong password in `.env`. If the volume was previously created with a different password, follow the "Changing the Database Password" steps in section 4 |
| `required variable POSTGRES_PASSWORD is missing a value` | Production settings were run without `.env` | Create `.env` and define `POSTGRES_PASSWORD` |
| `services.db.ports ... !reset` / yaml error | Docker Compose older than 2.24 | Update Docker Desktop / Compose plugin |
| Script exits saying `did not reach healthy state` | Application couldn't start (migration, schema, SMTP config, etc.) or slow server | Check the logs shown by the script; for slowness only, try `--timeout 300` / `-Timeout 300` |
| `git pull failed` | Local changes exist on the server code | Check with `git status`; revert changes or use `--skip-pull` |
| `/usr/bin/env: 'bash\r'` error | `deploy.sh` was saved with Windows line endings (CRLF) | `.gitattributes` prevents this; refresh the file with `git checkout -- scripts/deploy.sh` |
| `IllegalArgumentException: Set HELPDESK_MAIL_FROM` | Email is enabled but sender address is empty | Set `HELPDESK_MAIL_FROM` in `.env` or set `HELPDESK_MAIL_ENABLED=false` |

## 10. Security Notes
- Default passwords and demo users (`db/seed`, password `password123`) are for development only.
  Production settings (`docker-compose.prod.yml` / deploy script) automatically disable them.
- In production, the PostgreSQL port is not exposed and `POSTGRES_PASSWORD` is required.
- `/register` is publicly accessible and creates EMPLOYEE accounts only. If outsiders should not have accounts at all,
  restrict this page on internet-facing servers as described in section 14.
- One address may send 100 requests and 10 sign-in attempts per minute (`HELPDESK_MAX_REQUESTS`, `HELPDESK_LOGIN_ATTEMPTS`).
  The `X-Forwarded-For` header is ignored unless the request comes from `HELPDESK_TRUSTED_PROXIES`.
- The application does not serve HTTPS on its own: passwords travel over the network in plain text. Apply section 14 before exposing to the internet.
- Backup files contain user information and password hashes; do not commit them to the repo; restrict access.
- Never commit the `.env` file (it is defined in `.gitignore`).

## 11. Monitoring and Logging

### Health Check and Metrics
The application serves Spring Boot Actuator endpoints on a separate management port (**8081**):

| Address | Content |
|---|---|
| `/actuator/health` | Overall status and components |
| `/actuator/health/readiness` | Is the application and database connection ready (container health check uses this) |
| `/actuator/health/liveness` | Is the application alive |
| `/actuator/prometheus` | Metrics in Prometheus format |

This port does not require authentication, so it **must not be exposed externally**: do not add it
under `ports` in `docker-compose.yml`. When running outside Docker, it is accessible only from `localhost`.
The port can be changed with the `MANAGEMENT_PORT` environment variable and the listening address with
`MANAGEMENT_ADDRESS`. To check manually in Docker:

```bash
docker compose exec app wget -qO- http://localhost:8081/actuator/health
```

In addition to built-in metrics (HTTP requests, JVM, connection pool, scheduled tasks):

| Metric | Description |
|---|---|
| `helpdesk_requests{status}` | Request count by status |
| `helpdesk_requests_active{sla}` | Count of unresolved requests by SLA status |

### Prometheus and Grafana (Optional)
Add the following to the `.env` file and restart the application or deploy script:

```bash
COMPOSE_PROFILES=monitoring
GRAFANA_ADMIN_PASSWORD=strong-password
```

- **Grafana:** `http://localhost:3000` (user `admin`). The "IT Help Desk" dashboard comes pre-configured.
- **Prometheus:** `http://localhost:9090`. Alerts are on the `/alerts` page: application unreachable,
  more than 5% of requests returning server errors, and SLA breach.

Both are accessible only from the machine where they are installed. On a remote server, use an SSH tunnel:
`ssh -L 3000:localhost:3000 user@server`. Alerts are only visible on this page; no email is sent.
`GRAFANA_ADMIN_PASSWORD` is effective only on the first startup; change the password later from within Grafana.
To shut down, first run `docker compose --profile monitoring stop prometheus grafana`, then
remove the `COMPOSE_PROFILES` line.

### Logs
```bash
docker compose logs -f app                        # live monitoring
docker compose logs app | grep "request-id"       # all lines for a single request
```

| Event | Example line |
|---|---|
| Each request (excluding CSS/JS) | `GET /requests/5 200 21ms` |
| Login | `login succeeded user=... ip=...` / `login failed reason=BadCredentialsException ip=...` |
| Audit-logged operation | `audit action=STATUS_CHANGED entity=ServiceRequest#5 userId=2` |

Each line contains a request ID in brackets. The same ID is also returned in the response's `X-Request-Id` header;
when a user reports an error, the related log lines and error details can be found using this value.

Passwords, form fields, query parameters, and request descriptions are not written to request and audit log lines.
Usernames are also not logged on failed logins, because a user might accidentally type their password in the username field.

To write to a file outside Docker, set `LOGGING_FILE_NAME=logs/helpdesk.log`. Files rotate at 10 MB,
are retained for 14 days with a total limit of 200 MB.

## 12. Backup and Restore

All persistent data is in PostgreSQL. Also keep the `.env` file stored separately in a safe location.

### Taking a Backup
Backups can be taken while the application is running. Commands are the same on Linux, macOS, and PowerShell:

```bash
mkdir ../helpdesk-backup      # first time only; outside the repo directory
docker compose exec db pg_dump -U helpdesk_user -d ithelpdesk -Fc -f /tmp/helpdesk.dump
docker compose cp db:/tmp/helpdesk.dump ../helpdesk-backup/helpdesk-2026-12-28.dump
```

If you changed `POSTGRES_USER` or `POSTGRES_DB` in `.env`, update the names in the commands accordingly. In PowerShell 5.1,
do not use `pg_dump ... > file`: the redirect corrupts the binary file. Also copy the backup to a location other than the server.

### Restoring
**Deletes the existing database** and replaces it with the backup. First take a backup of the current state.

```bash
docker compose stop app
docker compose cp ../helpdesk-backup/helpdesk-2026-12-28.dump db:/tmp/restore.dump
docker compose exec db dropdb -U helpdesk_user ithelpdesk
docker compose exec db createdb -U helpdesk_user ithelpdesk
docker compose exec db pg_restore -U helpdesk_user -d ithelpdesk --exit-on-error /tmp/restore.dump
docker compose start app
```

Then verify that `docker compose ps` shows `healthy` and log in to check the latest requests.

## 13. Upgrade and Rollback

### Upgrading to a New Version
1. Verify that the latest CI run on `main` is green.
2. Take a backup (section 12) and note the current version: `git log -1 --format=%h`
3. Run `./scripts/deploy.sh` (Windows: `.\scripts\deploy.ps1`). There is a brief downtime while the container
   is being replaced, and users need to log in again because sessions are stored in memory.

### Rolling Back to a Previous Version

First check whether the new version added migrations:

```bash
git diff --name-only <previous-commit> HEAD -- src/main/resources/db/migration
```

**No files are listed:** the data fits both versions.

```bash
git checkout <previous-commit>
./scripts/deploy.sh --skip-pull      # Windows: .\scripts\deploy.ps1 -SkipPull
```

**Files are listed:** run the same two commands, then **restore the backup taken before the upgrade** (section 12). Data entered after the backup is lost.

> Do not skip the backup. The old version starts and the script reports success, but pages with new kinds of entries, such as the audit log, no longer open.
> This was seen in the [rollback test](independent-setup.md#3-upgrade-and-rollback).

After the issue is resolved, return to the branch with `git switch main`; otherwise the next `git pull` will fail.

### Stopping
```bash
docker compose --profile monitoring down      # removes containers, data persists
```

To restart, use the deploy script. Do not run `docker compose up` alone in production: it applies
development settings, which opens the PostgreSQL port and may load demo users.

## 14. HTTPS and Domain Name

The application speaks HTTP; HTTPS requires a reverse proxy in front. The example below uses
[Caddy](https://caddyserver.com/docs/), which obtains and renews certificates automatically.
Prerequisites: a domain name pointing to the server and ports 80 and 443 open to the outside.

1. Restrict the application to the server itself. In `.env`:
   ```bash
   APP_PORT=127.0.0.1:8080
   ```
   This step is required: ports published by Docker bypass `ufw` rules on Linux.
   Also set `HELPDESK_TRUSTED_PROXIES=172.16.0.0/12` (the Docker network, from which the proxy's requests arrive).
   Without it, all users share one address and block each other at the rate limit.
2. Set the first manager in `.env` as described in section 3 and run the deploy script.
3. Install Caddy on the server and write to `/etc/caddy/Caddyfile`:
   ```
   helpdesk.example.org {
       # Optional: only people inside can create accounts
       @register path /register*
       respond @register 403

       reverse_proxy 127.0.0.1:8080 {
           header_down Location ^http:// https://
           header_down Set-Cookie (.*) "$1; Secure"
       }
   }
   ```
4. Load with `sudo systemctl reload caddy` and log in at `https://helpdesk.example.org/login`.

The `header_down` lines are required: since the application doesn't know it's behind HTTPS, it writes
redirects with `http://` and doesn't add `Secure` to session cookies.

With `/register` restricted, new accounts are managed by the administrator through the SSH tunnel from step 2.
In this setup, the `ip=` field in login logs shows the Docker network address, not the user's; for real
addresses, enable Caddy's access log.

## 15. Go-Live Checklist

**Before Setup**
- [ ] `docker compose version` is 2.24 or later
- [ ] CI is green for `main`, findings in the Security tab have been reviewed
- [ ] Strong `POSTGRES_PASSWORD` in `.env`; if monitoring is enabled, `GRAFANA_ADMIN_PASSWORD` is also changed
- [ ] `pgdata` volume was not used in development
- [ ] Behind a reverse proxy, `HELPDESK_TRUSTED_PROXIES` is set; otherwise it is empty
- [ ] If email is enabled, `HELPDESK_MAIL_FROM` and SMTP credentials are entered

**After Setup**
- [ ] Deploy script printed `Deployment successful`; `docker compose ps` shows `app` and `db` as `healthy`
- [ ] `docker compose ps` output shows no published ports for `5432` and `8081`
- [ ] MANAGER account created, logged in, test request created
- [ ] Login with `ahmet.yilmaz` / `password123` is **rejected**, `/swagger-ui.html` returns 404
- [ ] If internet-facing: HTTPS works, `/register` returns 403 from outside, `http://server:8080` doesn't open
- [ ] First backup taken and test-restored in a separate environment

## 16. Verification Record

Tested on 28 December 2026 on `main` (`0e5869a`) with Linux, Docker Engine 29.10 and Compose 5.8:

| Tested | Result |
|---|---|
| `deploy.sh`: rejecting default password, clean volume deployment, re-deploy | Worked |
| Registration, login, request creation (on PostgreSQL) | Worked |
| Demo users: logging in during development, not loaded in production | Verified |
| Swagger 404 in production, `5432` and `8081` not exposed | Verified |
| Taking a backup, corrupting data and restoring, changing database password | Worked |
| Rolling back to a previous commit and re-upgrading (no migration in between) | Worked |
| Upgrade over three migrations, rollback with the backup, second upgrade (30 December, `756b504` and newer) | Worked, see [independent-setup.md](independent-setup.md) |
| Prometheus reading from the application, Grafana dashboard loading | Worked |
| HTTPS with Caddy, redirect, `Secure` cookie, `/register` 403 | Worked (with local certificate) |

Not tested: `deploy.ps1` (Windows), a real SMTP server, certificate acquisition with a real domain. Maven
dependencies were provided pre-downloaded in the image due to network restrictions in the test environment; the `Dockerfile` was not modified.
