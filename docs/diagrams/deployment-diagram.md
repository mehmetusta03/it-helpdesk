# Deployment Diagram

The settings and steps are described in the [deployment guide](../deployment.md).

## Production Environment

```mermaid
graph TB
    subgraph Client["Client"]
        Browser["Web browser<br/>Chrome / Firefox / Safari"]
    end

    PX["Reverse proxy, e.g. Caddy<br/>(optional, for HTTPS)"]
    SM["SMTP server<br/>(optional)"]

    subgraph DockerHost["Docker host"]
        subgraph AppContainer["app container"]
            SB["Spring Boot 3.2.1, Java 17<br/>embedded Tomcat :8080<br/>Actuator :8081 (not published)"]
        end
        subgraph DBContainer["db container"]
            PG["PostgreSQL 16<br/>:5432 (not published)"]
            VOL[("pgdata volume")]
        end
        subgraph Mon["monitoring profile (optional)"]
            PR["Prometheus<br/>127.0.0.1:9090"]
            GR["Grafana<br/>127.0.0.1:3000"]
        end
    end

    Browser -->|HTTP :8080| SB
    Browser -.->|HTTPS :443| PX
    PX -.->|HTTP :8080| SB
    SB -->|JDBC :5432| PG
    PG --- VOL
    SB -.-> SM
    PR -->|metrics :8081| SB
    GR --> PR

    style SB fill:#4a90d9,color:#fff
    style PG fill:#336791,color:#fff
```

The application itself serves HTTP only. HTTPS requires the reverse proxy.

## Docker Compose Configuration

```mermaid
graph LR
    subgraph compose["docker-compose.yml"]
        subgraph app["app service"]
            A1["build: ."]
            A2["port: 8080:8080"]
            A3["depends_on: db (healthy)"]
            A4["env: SPRING_DATASOURCE_*, FLYWAY_LOCATIONS"]
        end
        subgraph db["db service"]
            D1["image: postgres:16-alpine"]
            D2["port: 5432:5432"]
            D3["volume: pgdata"]
            D4["env: POSTGRES_DB=ithelpdesk"]
        end
    end

    app -->|JDBC| db
```

`docker-compose.prod.yml` is applied on top of this file in production. It removes the published database port, requires
`POSTGRES_PASSWORD`, does not load the demo users, and turns off Swagger UI.

## CI Pipeline Flow

```mermaid
graph LR
    A["Push to main / develop<br/>or PR to main"] --> C["Checkout"]
    C --> D["Set up JDK 17"]
    D --> E["mvn -B clean verify"]
    E --> G["Test and coverage summary,<br/>reports uploaded"]
    G --> F{"Tests<br/>passed?"}
    F -->|Yes| I["JAR uploaded<br/>Docker image build check"]
    F -->|No| J["Pipeline fails<br/>Docker job does not run"]

    style I fill:#27ae60,color:#fff
    style J fill:#e74c3c,color:#fff
```

CI does not deploy. A separate workflow runs the security scans (Gitleaks, CodeQL, Trivy).

## Environments

| Component | Production | Test |
|---|---|---|
| Database | PostgreSQL 16 | H2 (in-memory) |
| Configuration | `docker-compose.prod.yml` | `test` Spring profile |
| Port | 8080 (`APP_PORT`) | MockMvc, no fixed port |
| Schema | Flyway `db/migration` | The same Flyway migrations |
| Test types | — | Unit, integration, slice |
| Coverage tool | — | JaCoCo |

The current number of tests is in the [Week 6 regression report](../week6-regression-report.md) and the CI run summary.
