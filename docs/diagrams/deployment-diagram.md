# Dağıtım Diyagramı (Deployment Diagram)

## Üretim Ortamı (Production Environment)

```mermaid
graph TB
    subgraph Client["İstemci"]
        Browser["Web Tarayıcı<br/>Chrome / Firefox / Safari"]
    end

    subgraph DockerHost["Docker Host"]
        subgraph AppContainer["App Container"]
            SB["Spring Boot 3.2.1<br/>Java 17 (Temurin)<br/>Embedded Tomcat"]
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

    Browser -->|HTTPS :8080| SB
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

## Docker Compose Yapılandırması

```mermaid
graph LR
    subgraph compose["docker-compose.yml"]
        subgraph app["app service"]
            A1["image: it-helpdesk:latest"]
            A2["port: 8080:8080"]
            A3["depends_on: db"]
            A4["env: SPRING_PROFILES_ACTIVE=prod"]
        end
        subgraph db["db service"]
            D1["image: postgres:16"]
            D2["port: 5432:5432"]
            D3["volume: pgdata:/var/lib/postgresql/data"]
            D4["env: POSTGRES_DB=ithelpdesk"]
        end
    end

    app -->|JDBC| db
```

## CI/CD Pipeline Akışı

```mermaid
graph LR
    A["Commit & Push"] --> B["GitHub Actions<br/>Trigger"]
    B --> C["Checkout<br/>actions/checkout@v4"]
    C --> D["Setup JDK 17<br/>actions/setup-java@v4"]
    D --> E["Maven Build<br/>mvn -B clean verify"]
    E --> F{"Testler<br/>Başarılı?"}
    F -->|Evet| G["JaCoCo Report<br/>Upload Artifact"]
    F -->|Hayır| H["Pipeline Fail<br/>Hata Bildirimi"]
    G --> I["✅ Build Başarılı"]
    H --> J["❌ Build Başarısız"]

    style I fill:#27ae60,color:#fff
    style J fill:#e74c3c,color:#fff
```

## Test Ortamı

| Bileşen | Üretim (Production) | Test |
|---|---|---|
| Veritabanı | PostgreSQL 16 | H2 (in-memory) |
| Profil | `prod` | `test` |
| Port | 8080 | rastgele (SpringBootTest) |
| Test Türleri | — | Unit, Integration, Slice |
| Test Sayısı | — | 95 test (@Test) |
| Kapsam Aracı | — | JaCoCo |
