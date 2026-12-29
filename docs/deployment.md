# Deployment Guide

**Version:** 1.0 (final, 28 December 2026) · **Jira:** KAN-30 · **Prepared by:** Ruhi Ensar Baştopçu

This document explains how to install, update, back up and monitor the application in the development and
production environments. The deploy scripts and the application interface print Turkish messages; where this guide
quotes one, a translation follows it.

| What do you want to do? | Section |
|---|---|
| Try the application on my own computer | [2](#2-quick-start) |
| Install it on a server | [3](#3-production-deployment-automated-script), then [the checklist in section 15](#15-go-live-checklist) |
| Change settings or email | [4](#4-environment-variables) |
| Back up or restore | [12](#12-backup-and-restore) |
| Move to a new version or return to an old one | [13](#13-update-and-rollback) |
| Add a domain name and HTTPS | [14](#14-https-and-domain-name) |
| Solve an error | [9](#9-troubleshooting) |

## 1. Requirements
- Docker and Docker Compose **v2.24 or later** (Docker Desktop, or Docker Engine + the Compose plugin on Linux).
  Check the version with `docker compose version`.
- Free ports: **8080** (application) and, in development, **5432** (PostgreSQL).
  With the production settings (section 3) the PostgreSQL port is not published.
- For the deploy script: `bash` on Linux/macOS, PowerShell 5.1+ on Windows (included with Windows), and `git`.

## 2. Quick Start

```bash
git clone https://github.com/mehmetusta03/it-helpdesk.git
cd it-helpdesk

# (Optional) set your own passwords
cp .env.example .env
# edit the .env file

docker compose up --build
```

The application opens at `http://localhost:8080`. The first build can take a few minutes because it downloads the
dependencies; later builds are faster thanks to the Docker layer cache.

If you do not create `.env`, the default (development) values in `docker-compose.yml` are used.

This command is for **development**: the demo users are loaded and the PostgreSQL port is published.
To install on a server, use the deploy script in section 3.

## 3. Production Deployment (automated script)

Production is installed with one command. The script pulls the latest code, builds the image, starts the containers
with the production settings and waits until the application is healthy.

```bash
# Once, at the first installation:
cp .env.example .env              # Windows: Copy-Item .env.example .env
# In .env, change at least POSTGRES_PASSWORD to a strong password, and enter the first manager account
# in HELPDESK_ADMIN_USERNAME and HELPDESK_ADMIN_PASSWORD.

# Linux / macOS / Git Bash
./scripts/deploy.sh

# Windows (PowerShell)
.\scripts\deploy.ps1
```

For every later update, run the same command again. Data is kept because it is stored in the `pgdata` volume;
new migrations are applied automatically when the application starts.

### What the script does
1. **Pre-checks:** It checks that `docker`, `docker compose` and the Docker service work, that the `.env` file exists,
   and that `POSTGRES_PASSWORD` is not empty or left at a default value (`change-me`, `helpdesk_pass`).
2. **`git pull --ff-only`:** It pulls the latest code. If there are local changes or a diverged history, the script
   stops (it does not silently merge the code on the server).
3. **Build:** `docker compose build`
4. **Start:** `docker compose up -d --remove-orphans --wait`. The containers start in the background and the script
   waits for the health checks of both the database and the application.
5. **Result:** On success it prints the container status and the address, and removes old untagged images
   (`docker image prune -f`). If the time runs out, it shows the last 100 log lines of the application and exits
   with **error code 1** (so the failure can be caught when the script is called from CI or another script).

### Options

| Bash (`deploy.sh`) | PowerShell (`deploy.ps1`) | Description |
|---|---|---|
| `--skip-pull` | `-SkipPull` | Deploys the current code without `git pull` |
| `--timeout 300` | `-Timeout 300` | Maximum wait for the health check (seconds, default 180). In Bash, the `DEPLOY_TIMEOUT` environment variable can also be used |
| `--dev` | `-Dev` | Runs with the development settings, without `docker-compose.prod.yml` |
| `--help` | `Get-Help .\scripts\deploy.ps1` | Shows usage information |

If you get the error `running scripts is disabled on this system` on Windows:
`powershell -ExecutionPolicy Bypass -File .\scripts\deploy.ps1`

### Production settings (`docker-compose.prod.yml`)
The script applies `docker-compose.prod.yml` on top of `docker-compose.yml`. To run it by hand:

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build --wait
```

| Setting | Development (`docker-compose.yml`) | Production (`+ docker-compose.prod.yml`) |
|---|---|---|
| PostgreSQL port | `5432` published | Not published; only the application container can reach it |
| `POSTGRES_PASSWORD` | `helpdesk_pass` if not set | **Required**; compose does not start if it is missing from `.env` |
| Demo users (`db/seed`) | Loaded | **Not loaded** (`FLYWAY_LOCATIONS=classpath:db/migration`; the value in `.env` is ignored) |
| Restart | None | `restart: unless-stopped` (starts again after a crash or a server restart) |
| Application port | `8080` | `APP_PORT` (default `8080`) |
| Thymeleaf template cache | Off | On |
| Swagger UI / OpenAPI document | On (requires sign-in) | Off |
| Log size | Unlimited | At most 3 x 10 MB per container |

#### First manager account
Production has no demo users, and `/register` opens every account with the **EMPLOYEE** role. The first MANAGER account is
created when the application starts, from `HELPDESK_ADMIN_USERNAME` and `HELPDESK_ADMIN_PASSWORD` (at least 8 characters) in
the `.env` file:

- This happens only if the database has no MANAGER. Later starts do not change the password or add an account.
- If the user name is already taken, that account does not become a manager. The log shows a warning; choose another name.
- If the values are empty, the application starts, but the log shows the warning `No MANAGER account exists`. If the
  password is too short, the application does not start.

After the first sign-in, change the password on the `/profile` page and delete the value of `HELPDESK_ADMIN_PASSWORD` from `.env`.
Technicians and other managers register on `/register`; a manager then gives them their role on the `/manager/users` page.

> **Do not move a development database to production.** The production settings only stop *adding* demo users; they do
> not delete existing ones. If the same `pgdata` volume was used with the development settings before, `zeynep.kaya`
> (MANAGER) can also sign in to production with `password123`. In addition, because of the `V1_1` record, the
> application does not start
> (`Detected applied migration not resolved locally: 1.1`).
> Start production with an empty volume. If you do not need the data in it: `docker compose down -v`.

## 4. Environment Variables

All variables are read from the `.env` file (example: `.env.example`).

| Variable | Default | Description |
|---|---|---|
| `POSTGRES_DB` | `ithelpdesk` | Database name |
| `POSTGRES_USER` | `helpdesk_user` | Database user |
| `POSTGRES_PASSWORD` | `helpdesk_pass` | Database password (**always change it in production**) |
| `FLYWAY_LOCATIONS` | `classpath:db/migration,classpath:db/seed` | Flyway migration folders. Use `classpath:db/migration` to leave out the demo users. Always `classpath:db/migration` in the production settings |
| `HELPDESK_ADMIN_USERNAME` | (empty) | User name of the first MANAGER account. Used only if there is no MANAGER (section 3) |
| `HELPDESK_ADMIN_PASSWORD` | (empty) | Password of the first MANAGER account, at least 8 characters. Delete it after the first sign-in |
| `API_DOCS_ENABLED` | `true` | Swagger UI (`/swagger-ui.html`) and OpenAPI document (`/v3/api-docs`). Always `false` in the production settings |
| `LOG_LEVEL` | `INFO` | Application log level (`DEBUG`, `INFO`, `WARN`, `ERROR`) |
| `COMPOSE_PROFILES` | (empty) | When set to `monitoring`, Prometheus and Grafana also start (section 11) |
| `GRAFANA_ADMIN_PASSWORD` | `admin` | Initial password of the Grafana `admin` user |
| `APP_PORT` | `8080` | Production settings only: the port on which the application is published on the server. With `127.0.0.1:8080` it can be reached only from the server itself (section 14) |

Compose passes the `POSTGRES_*` values to the application as `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and
`SPRING_DATASOURCE_PASSWORD`; you do not need to define these separately. A variable that is written in `.env` but not
used in the compose file does not reach the application.

### Changing the database password
`POSTGRES_PASSWORD` is used only when the volume is first created. Changing it later in `.env` is not enough by itself;
change the password in the database first:

```bash
docker compose exec db psql -U helpdesk_user -d ithelpdesk -c "ALTER USER helpdesk_user PASSWORD 'new-password'"
# Update POSTGRES_PASSWORD in .env to the same value, then:
./scripts/deploy.sh --skip-pull
```

### Email notifications (optional)
Email delivery is off by default. To turn it on, set the following in the `.env` file and run the deploy script
again (details: `README.md` > "Email notifications").

| Variable | Default | Description |
|---|---|---|
| `HELPDESK_MAIL_ENABLED` | `false` | When `true`, notifications are also sent by email |
| `HELPDESK_MAIL_FROM` | (empty) | Sender address. **Required** when `HELPDESK_MAIL_ENABLED=true`; the application does not start if it is empty |
| `SPRING_MAIL_HOST` | `localhost` | SMTP server |
| `SPRING_MAIL_PORT` | `587` | SMTP port |
| `SPRING_MAIL_USERNAME` | (empty) | SMTP user name |
| `SPRING_MAIL_PASSWORD` | (empty) | SMTP password / app password (**do not write it anywhere except `.env`**) |
| `SMTP_AUTH` | `true` | SMTP authentication |
| `SMTP_STARTTLS` | `true` | Enables and requires STARTTLS. Use `false` for a test server without encryption |

The SMTP connection, read and write timeouts are 5 seconds (`application.properties`). An SMTP error does not
stop the application; the in-app notification is still created.

## 5. Docker Image
The `Dockerfile` has two stages:
1. **build:** Dependencies are downloaded in the Maven image (a separate layer) and the jar is compiled.
2. **runtime:** The jar runs as a non-root user in a small image that contains only the JRE.

The container health check queries `http://localhost:8081/actuator/health/readiness` (defined in both the `Dockerfile`
and `docker-compose.yml`). If the database connection is lost, the container becomes `unhealthy` (section 11).
The container becomes `healthy` after the application starts; this is visible in `docker compose ps`.
The application does not start until PostgreSQL is ready (`depends_on` + the `pg_isready` check).

## 6. Database and Migrations (Flyway)

The schema is managed by **Flyway** through versioned migrations. At every start, the application applies the pending
migrations in order, and then Hibernate validates that the entities match the schema
(`spring.jpa.hibernate.ddl-auto=validate`). Hibernate no longer changes the schema itself; if there is a mismatch,
the application does not start and logs the error.

### Folders

| Folder | Content | When it runs |
|---|---|---|
| `src/main/resources/db/migration` | Schema migrations (`V1__baseline_schema.sql`, ...) | In every environment (including tests) |
| `src/main/resources/db/seed` | Demo users (`V1_1__seed_demo_users.sql`) | Only when `FLYWAY_LOCATIONS` includes this folder |

Applied migrations are kept in the `flyway_schema_history` table in the database:

```bash
docker compose exec db psql -U helpdesk_user -d ithelpdesk \
  -c "select version, description, success from flyway_schema_history order by installed_rank"
```

### Demo users
With the default setting (`FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/seed`) the following users are added.
The password of each is **`password123`**:

| User name | Role |
|---|---|
| `ahmet.yilmaz` | EMPLOYEE |
| `elif.demir` | TECHNICIAN |
| `can.ozturk` | TECHNICIAN |
| `zeynep.kaya` | MANAGER |

The old `data.sql` was removed: it never ran on PostgreSQL, and the BCrypt hash in it did not match `password123`.
The hash in the new seed file has been verified. If the same user name already exists, the row is skipped.

The production settings (`docker-compose.prod.yml`) leave out the demo users automatically. To leave them out without
the production settings, write `FLYWAY_LOCATIONS=classpath:db/migration` in the `.env` file.

### Existing (pre-Flyway) databases
A database created with `ddl-auto=update` before Flyway already has the tables.
With `spring.flyway.baseline-on-migrate=true` and `baseline-version=1`, Flyway marks this database as V1, skips V1 and
continues with the later migrations (e.g. demo users). No data is lost and nothing else needs to be done.
For a clean start, use `docker compose down -v`.

### Adding a new migration (team rule)
1. When you change an entity (new field, new table, new enum value), add a new file under `db/migration`
   **in the same commit**, with the next free version: `V5__add_xxx_column.sql`, `V6__...`.
2. **Never change a migration file that has been applied**: Flyway reports a checksum error and the application does not
   start. If a correction is needed, write a new migration.
3. Write SQL that runs on both PostgreSQL and H2 (the tests run the same migrations on H2).
   If `mvn -B clean verify` passes, the migration has been verified on H2.
4. Enum columns have a `CHECK` constraint (e.g. `users_role_check`). If you add a new value to an enum, update the
   constraint as well:
   ```sql
   ALTER TABLE service_requests DROP CONSTRAINT service_requests_status_check;
   ALTER TABLE service_requests ADD CONSTRAINT service_requests_status_check
       CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'REOPENED', 'NEW_VALUE'));
   ```

### Resetting the data
Data is stored in the `pgdata` Docker volume. The following command **permanently deletes all data**; take a backup
before using it in production (section 12):
```bash
docker compose down -v
```
At the next start, Flyway creates the schema from scratch (and the demo users, with the development settings).

## 7. Running Locally (without Docker)
PostgreSQL must be running on `localhost:5432` with the credentials in `application.properties`:

```bash
mvn spring-boot:run
```

The tests use an H2 database. The test profile builds the schema with the same Flyway migrations
(without the demo users), so every test run also verifies the migrations:

```bash
mvn -B clean verify
```

## 8. CI
GitHub Actions (`.github/workflows/ci.yml`) runs two jobs on every push to the `main` and `develop` branches and
on every PR opened against `main`:

| Job | What it does |
|---|---|
| Build, Test & Coverage | Runs `mvn -B clean verify` with JDK 17; writes a test and coverage summary to the job page; uploads the JaCoCo report, the test reports and the JAR as artifacts kept for 14 days |
| Docker Image Build Check | Builds the Docker image if the tests pass. The image is not pushed to any registry |

CI does not deploy to a server automatically. A new version is installed by running the deploy script on the server
(section 13). The browser tests (`ui-tests/`) do not run in CI; they are run by hand.

### Security scanning
A separate workflow (`.github/workflows/security.yml`) runs on the same pushes and PRs, and every Monday at 06:00 (Türkiye time):

| Job | What it scans | If there is a finding |
|---|---|---|
| Secret Scan (Gitleaks) | Passwords, tokens and keys in the whole git history | The job fails |
| Code Scan (CodeQL) | Java source code | Written to the Security > Code scanning tab |
| Dependency & Image Scan (Trivy) | Dockerfile settings, the Docker image and the Maven dependencies in the JAR (HIGH/CRITICAL) | A Dockerfile problem fails the job; vulnerabilities are written to the job summary and the Security tab and do not stop the job |

If Gitleaks finds a value, deleting it from the file is not enough, because it stays in the history: first revoke and
replace that password or token.

## 9. Troubleshooting

| Symptom | Possible cause | Solution |
|---|---|---|
| `port is already allocated` | 8080 or 5432 is used by another process | Stop that process or change the port mapping in `docker-compose.yml` |
| `password authentication failed for user` | The volume was created earlier with a different password | Make the password in the database match the one in `.env` (section 4, "Changing the database password"). If you do not need the data, `docker compose down -v` |
| Dependencies cannot be downloaded during the build | Internet / proxy problem | Check the connection and try `docker compose build --no-cache` |
| Cannot sign in | The database is empty and has no users | In development, try the demo users (`password123`); production has no demo users, so create the first manager account through `.env` (section 3). Check for errors with `docker compose logs app` |
| `429 - Çok Fazla İstek` (Too Many Requests) | More than 100 requests per minute came from the same IP address (CSS and JS files also count) | Wait one minute. The default limit is set in `RateLimitFilter` (`helpdesk.rate-limit.max-requests`); `docker-compose.yml` does not pass a variable for it |
| `Detected applied migration not resolved locally: 1.1` | A development database is used with the production settings and a new migration was added | Install production with an empty volume (section 3) |
| `Schema-validation: missing column/table` | An entity changed but no migration was added | Add a new `V<n>__...sql` under `db/migration` (section 6) |
| `Validate failed: Migration checksum mismatch` | An applied migration file was changed | Restore the file and write the change as a new migration |
| The deploy script says `POSTGRES_PASSWORD varsayılan değerde` (is at its default value) | `.env` was copied from the example and the password was not changed | Set a strong password in `.env`. If the volume was created earlier with another password, follow "Changing the database password" in section 4 |
| `required variable POSTGRES_PASSWORD is missing a value` | The production settings were run without `.env` | Create `.env` and define `POSTGRES_PASSWORD` |
| `services.db.ports ... !reset` / yaml error | Docker Compose is older than 2.24 | Update Docker Desktop / the Compose plugin |
| The script exits with `sağlıklı duruma geçmedi` (did not become healthy) | The application could not start (migration, schema, SMTP setting etc.) or the server is slow | Read the logs the script shows; if it is only slow, try `--timeout 300` / `-Timeout 300` |
| `git pull başarısız` (git pull failed) | The code on the server has local changes | Check with `git status`; revert the changes or use `--skip-pull` |
| `/usr/bin/env: 'bash\r'` error | `deploy.sh` was saved with Windows line endings (CRLF) | `.gitattributes` prevents this; restore the file with `git checkout -- scripts/deploy.sh` |
| `IllegalArgumentException: Set HELPDESK_MAIL_FROM` | Email is on but the sender address is empty | Set `HELPDESK_MAIL_FROM` in `.env` or set `HELPDESK_MAIL_ENABLED=false` |
| `Flyway upgrade recommended: PostgreSQL 16 ...` warning in the log | The Flyway version in Spring Boot 3.2 (9.22) does not officially list PG16 | It is only a warning; it was tested and works on PostgreSQL 16 |

## 10. Security Notes
- The default passwords and demo users (`db/seed`, password `password123`) are for development only.
  The production settings (`docker-compose.prod.yml` / the deploy script) turn them off automatically.
- In production the PostgreSQL port is not published and `POSTGRES_PASSWORD` is required.
- `/register` is open to everyone but opens only EMPLOYEE accounts. Only a MANAGER changes roles, on `/manager/users`.
  If people outside the organization should not be able to register, close the page as described in section 14.
- The rate limit identifies the client by the `X-Forwarded-For` header. If the application port is exposed directly,
  the limit can be bypassed by forging this header; behind a reverse proxy, the proxy writes the header.
- The application does not serve HTTPS by itself: passwords cross the network in plain text. Apply section 14 before
  exposing it to the internet.
- Backup files contain user information and password hashes; do not put them in the repository, and limit access to them.
- Never commit the `.env` file (it is listed in `.gitignore`).

## 11. Monitoring and Logging

### Health check and metrics
The application serves the Spring Boot Actuator endpoints on a separate management port (**8081**):

| Address | Content |
|---|---|
| `/actuator/health` | Overall status and components |
| `/actuator/health/readiness` | Whether the application and database connection are ready (used by the container health check) |
| `/actuator/health/liveness` | Whether the application is alive |
| `/actuator/prometheus` | Metrics in Prometheus format |

This port does not require sign-in, so it **must not be published**: do not add it under `ports` in
`docker-compose.yml`. Outside Docker it can be reached only from `localhost`. The port is changed with the
`MANAGEMENT_PORT` environment variable and the listening address with `MANAGEMENT_ADDRESS`. To look at it by hand in Docker:

```bash
docker compose exec app wget -qO- http://localhost:8081/actuator/health
```

In addition to the built-in metrics (HTTP requests, JVM, connection pool, scheduled tasks):

| Metric | Description |
|---|---|
| `helpdesk_requests{status}` | Number of requests by status |
| `helpdesk_requests_active{sla}` | Number of unresolved requests by SLA status |

### Prometheus and Grafana (optional)
Write the following in the `.env` file and restart the application or run the deploy script again:

```bash
COMPOSE_PROFILES=monitoring
GRAFANA_ADMIN_PASSWORD=a-strong-password
```

- **Grafana:** `http://localhost:3000` (user `admin`). The "IT Help Desk" dashboard is preinstalled.
- **Prometheus:** `http://localhost:9090`. Alerts are on the `/alerts` page: application unreachable,
  more than 5% of requests returning a server error, and SLA breach.

Both open only from the computer they are installed on. On a remote server, use an SSH tunnel:
`ssh -L 3000:localhost:3000 user@server`. Alerts appear only on this page; no email is sent.
`GRAFANA_ADMIN_PASSWORD` applies only at the first start; change the password later inside Grafana.
To turn monitoring off, first run `docker compose --profile monitoring stop prometheus grafana`, then
delete the `COMPOSE_PROFILES` line.

### Logs
```bash
docker compose logs -f app                      # follow live
docker compose logs app | grep "request-id"     # all lines of a single request
```

| Event | Example line |
|---|---|
| Every request (except CSS/JS) | `GET /requests/5 200 21ms` |
| Sign-in | `login succeeded user=... ip=...` / `login failed reason=BadCredentialsException ip=...` |
| Operation that creates an audit record | `audit action=STATUS_CHANGED entity=ServiceRequest#5 userId=2` |

Every line contains the request ID in square brackets. The same ID is returned in the `X-Request-Id` response header;
when a user reports an error, this value finds the related lines and the error details.

Passwords, form fields, query parameters and request descriptions are not written to the request and audit lines.
The user name is not written for failed sign-ins either, because a password may be typed into that field by mistake.

To write to a file outside Docker, set `LOGGING_FILE_NAME=logs/helpdesk.log`. Files rotate at 10 MB and are kept for
14 days, up to 200 MB in total.

## 12. Backup and Restore

All persistent data is in PostgreSQL. Keep the `.env` file in a safe place as well.

### Taking a backup
It can be taken while the application is running. The commands are the same on Linux, macOS and PowerShell:

```bash
mkdir ../helpdesk-backup      # first time only; outside the repository folder
docker compose exec db pg_dump -U helpdesk_user -d ithelpdesk -Fc -f /tmp/helpdesk.dump
docker compose cp db:/tmp/helpdesk.dump ../helpdesk-backup/helpdesk-2026-12-28.dump
```

If you changed `POSTGRES_USER` or `POSTGRES_DB` in `.env`, change the names in the commands too. In PowerShell 5.1, do
not use `pg_dump ... > file`: the redirection corrupts the binary file. Also copy the backup somewhere other than the server.

### Restoring
This **deletes the current database** and replaces it with the backup. First take a backup of the current state too.

```bash
docker compose stop app
docker compose cp ../helpdesk-backup/helpdesk-2026-12-28.dump db:/tmp/restore.dump
docker compose exec db dropdb -U helpdesk_user ithelpdesk
docker compose exec db createdb -U helpdesk_user ithelpdesk
docker compose exec db pg_restore -U helpdesk_user -d ithelpdesk --exit-on-error /tmp/restore.dump
docker compose start app
```

Then check that `docker compose ps` shows `healthy`, sign in, and check the latest requests.

## 13. Update and Rollback

### Moving to a new version
1. Check that the latest CI run on `main` is green.
2. Take a backup (section 12) and note the running version: `git log -1 --format=%h`
3. Run `./scripts/deploy.sh` (Windows: `.\scripts\deploy.ps1`). There is a short interruption while the container is
   replaced, and users must sign in again because sessions are kept in memory.

### Returning to the previous version
```bash
git checkout <previous-commit>
./scripts/deploy.sh --skip-pull      # Windows: .\scripts\deploy.ps1 -SkipPull
```

Flyway does not reverse migrations. If a file was added under `db/migration` between the two versions, the old code may
not start with the new schema; in that case also restore the backup taken before the update. Data entered after the
backup is lost.

When the problem is solved, return to the branch with `git switch main`; otherwise the next `git pull` fails.

### Stopping
```bash
docker compose --profile monitoring down      # removes the containers, keeps the data
```

Use the deploy script to start again. In production, do not run `docker compose up` by itself: it applies the
development settings, so it publishes the PostgreSQL port and may load the demo users.

## 14. HTTPS and Domain Name

The application speaks HTTP; for HTTPS, a reverse proxy is placed in front of it. The example below is for
[Caddy](https://caddyserver.com/docs/), which obtains and renews the certificate itself. Prerequisites: a domain name
that points to the server, and ports 80 and 443 open to the outside.

1. Open the application only to the server itself. In `.env`:
   ```bash
   APP_PORT=127.0.0.1:8080
   ```
   This step is required: ports published by Docker bypass `ufw` rules on Linux.
2. Define the first manager account in `.env` (section 3) and run the deploy script.
3. Install Caddy on the server and write this in `/etc/caddy/Caddyfile`:
   ```
   helpdesk.example.org {
       # Optional: prevents registration from the outside
       @register path /register*
       respond @register 403

       reverse_proxy 127.0.0.1:8080 {
           header_down Location ^http:// https://
           header_down Set-Cookie (.*) "$1; Secure"
       }
   }
   ```
4. Load it with `sudo systemctl reload caddy` and sign in at `https://helpdesk.example.org/login`.

The `header_down` lines are required: the application does not know it is behind HTTPS, so it writes redirects with
`http://` and does not add `Secure` to the session cookie.

While `/register` is closed, new accounts are created through an SSH tunnel (`ssh -L 8080:localhost:8080 user@server`, then
`http://localhost:8080/register`). In this setup the
`ip=` field in the sign-in logs shows the address of the Docker network, not the user's; for the real addresses, turn on
Caddy's access log.

## 15. Go-Live Checklist

**Before installation**
- [ ] `docker compose version` is 2.24 or later
- [ ] CI is green for `main`, and the findings in the Security tab have been reviewed
- [ ] `.env` contains a strong `POSTGRES_PASSWORD`; if monitoring will be used, `GRAFANA_ADMIN_PASSWORD` was changed too
- [ ] The `pgdata` volume was not used in development
- [ ] If email will be used, `HELPDESK_MAIL_FROM` and the SMTP details were entered

**After installation**
- [ ] The deploy script printed `Deployment başarılı` (Deployment successful); `app` and `db` are `healthy` in `docker compose ps`
- [ ] The output of `docker compose ps` shows no published port for `5432` and `8081`
- [ ] Signed in with the first MANAGER account, changed its password, and deleted `HELPDESK_ADMIN_PASSWORD` from `.env`
- [ ] A technician account was given its role on `/manager/users`, and a trial request was opened
- [ ] Sign-in with `ahmet.yilmaz` / `password123` is **rejected**, and `/swagger-ui.html` returns 404
- [ ] If exposed to the internet: HTTPS works, `/register` returns 403 from the outside if registration was closed, and `http://server:8080` does not open
- [ ] The first backup was taken and restored in a trial environment

## 16. Verification Record

Tried on 28 December 2026 on `main` (`0e5869a`), with Linux, Docker Engine 29.10 and Compose 5.8:

| What was tried | Result |
|---|---|
| `deploy.sh`: rejecting the default password, installing on an empty volume, deploying again | Worked |
| Registration, sign-in, opening a request (on PostgreSQL) | Worked |
| Demo users: can sign in in development, not loaded in production | Verified |
| In production, Swagger returns 404 and `5432` and `8081` are closed to the outside | Verified |
| Taking a backup, damaging the data and restoring it, changing the database password | Worked |
| Returning to the previous commit and updating again (no migration in between) | Worked |
| Prometheus reads the application, the Grafana dashboard loads | Worked |
| HTTPS with Caddy, redirects, `Secure` cookie, `/register` 403 | Worked (with a local certificate) |

Not tried: `deploy.ps1` (Windows), a real SMTP server, obtaining a certificate with a real domain name. Because of a
network restriction in the test environment, the Maven dependencies were supplied to the image already downloaded; the
`Dockerfile` was not changed.
