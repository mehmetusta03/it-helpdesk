# Architecture / Component Diagram

## Layered Architecture

```mermaid
graph TB
    subgraph Client["Client Layer"]
        Browser["Web Browser"]
    end

    subgraph Presentation["Presentation Layer"]
        TC["Thymeleaf Templates"]
        SC["Spring Security<br/>Filter Chain"]
        subgraph Controllers["Controllers"]
            AC["AuthController"]
            DBC["DashboardController"]
            SRC["ServiceRequestController"]
            NC["NotificationController"]
            CC["CommentController"]
        end
    end

    subgraph Business["Business Layer"]
        subgraph Services["Services"]
            US["UserService"]
            SRS["ServiceRequestService"]
            STS["StatusTransitionService"]
            SLAS["SlaService"]
            NS["NotificationService"]
            CMS["CommentService"]
            ALS["AuditLogService"]
            DS["DashboardService"]
        end
    end

    subgraph Data["Data Access Layer"]
        subgraph Repositories["Repositories (Spring Data JPA)"]
            UR["UserRepository"]
            SRR["ServiceRequestRepository"]
            ALR["AuditLogRepository"]
            NR["NotificationRepository"]
            CR["CommentRepository"]
        end
    end

    subgraph Database["Database Layer"]
        PG["PostgreSQL 16<br/>(Production)"]
        H2["H2 Database<br/>(Test)"]
    end

    Browser -->|HTTP| SC
    SC -->|Auth| Controllers
    Controllers -->|Model| TC
    TC -->|HTML| Browser

    AC --> US
    DBC --> DS
    SRC --> SRS
    NC --> NS
    CC --> CMS

    SRS --> STS
    SRS --> SLAS
    SRS --> NS
    SRS --> ALS
    CMS --> ALS
    CMS --> NS
    DS --> SRS

    US --> UR
    SRS --> SRR
    ALS --> ALR
    NS --> NR
    CMS --> CR

    Repositories -->|JPA/Hibernate| PG
    Repositories -.->|Test Profile| H2
```

## Component Dependencies

```mermaid
graph LR
    subgraph Core["Core Components"]
        SRS["ServiceRequestService"]
        STS["StatusTransitionService"]
        SLAS["SlaService"]
    end

    subgraph Support["Support Components"]
        NS["NotificationService"]
        CMS["CommentService"]
        ALS["AuditLogService"]
    end

    subgraph Security["Security"]
        SC["SecurityConfig"]
        US["UserService"]
    end

    SRS --> STS
    SRS --> SLAS
    SRS --> NS
    SRS --> ALS
    CMS --> NS
    CMS --> ALS
    SC --> US

    style SRS fill:#4a90d9,color:#fff
    style STS fill:#7ab648,color:#fff
    style SLAS fill:#7ab648,color:#fff
    style NS fill:#f5a623,color:#fff
    style CMS fill:#f5a623,color:#fff
    style ALS fill:#d0021b,color:#fff
    style SC fill:#9b59b6,color:#fff
    style US fill:#9b59b6,color:#fff
```
