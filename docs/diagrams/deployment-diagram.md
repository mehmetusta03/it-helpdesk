# Deployment Diagram

## Docker Compose Environment

```mermaid
graph TB
    subgraph Client["Client"]
        Browser["Web Browser<br/>Chrome / Firefox / Safari"]
    end

    subgraph DockerHost["Docker Host"]
        subgraph AppContainer["App Container"]
            SB["Spring Boot 3.5.16<br/>Java 17 (Temurin)<br/>Embedded Tomcat"]
            TH["Thymeleaf<br/>Template Engine"]
            SS["Spring Security<br/>BCrypt Encoder"]
            JPA["Spring Data JPA<br/>Hibernate ORM"]
        end
        subgraph DBContainer["DB Container"]
            PG["PostgreSQL 16<br/>Port: 5432"]
            VOL[("Data Volume<br/>pgdata")]
        end
    end

    subgraph CI["CI/CD Pipeline"]
        GH["GitHub Repository<br/>mehmetusta03/it-helpdesk"]
        GA["GitHub Actions<br/>CI Workflow"]
        MVN["Maven Build<br/>+ JaCoCo Coverage"]
    end

    Browser -->|HTTP :8080| SB
    SB --> TH
    SB --> SS
    SB --> JPA
    JPA -->|JDBC :5432| PG
    PG --- VOL

    GH -->|push to main| GA
    GA --> MVN
    MVN -->|test report| GA

    style SB fill:#4a90d9,color:#fff
    style PG fill:#336791,color:#fff
    style GA fill:#2088FF,color:#fff
    style GH fill:#24292e,color:#fff
```

## Docker Compose Configuration

```mermaid
graph LR
    subgraph compose["docker-compose.yml"]
        subgraph app["app service"]
            A1["built from Dockerfile"]
            A2["port: 8080:8080"]
            A3["depends_on: db"]
            A4["settings from .env"]
        end
        subgraph db["db service"]
            D1["image: postgres:16-alpine"]
            D2["port: 5432:5432"]
            D3["volume: pgdata:/var/lib/postgresql/data"]
            D4["env: POSTGRES_DB=ithelpdesk"]
        end
    end

    app -->|JDBC| db
```

## CI Pipeline Flow

```mermaid
graph LR
    A["Pull request<br/>or push to main"] --> B["Build, tests,<br/>JaCoCo report"]
    B --> C["Docker image<br/>build check"]
    B --> D["Smoke test:<br/>Docker Compose, update of a filled database,<br/>request lifecycle, browser tests"]
    A --> S["Security scan:<br/>Gitleaks, CodeQL, Trivy"]
    C --> G{"Checks green and<br/>one approval?"}
    D --> G
    G -->|Yes| M["Merge possible"]
    G -->|No| X["Merge blocked"]
```

The security scan runs on every pull request, but it is not one of the three checks that GitHub requires for a merge.
There is no automatic deployment.

## Environments

| Component | Docker Compose | Maven tests |
|---|---|---|
| Database | PostgreSQL 16 | H2 (in memory) |
| Schema | Flyway V1 to V4 | Flyway V1 to V4 |
| Port | 8080 | None or random |
| Tests | Request lifecycle, 50 browser tests | 247 unit and integration tests |
