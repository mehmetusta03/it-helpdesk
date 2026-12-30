# Architecture / Component Diagram

## Layered Architecture

```mermaid
graph TB
    subgraph Client["Client Layer"]
        Browser["Web Browser"]
    end

    subgraph Presentation["Presentation Layer"]
        TC["Thymeleaf Templates"]
        RL["RateLimitFilter"]
        SC["Spring Security<br/>Filter Chain"]
        XF["XssFilter"]
        subgraph Controllers["Controllers"]
            AC["AuthController"]
            DBC["DashboardController"]
            SRC["ServiceRequestController"]
            NC["NotificationController"]
            PC["ProfileController"]
            RC["ReportController"]
            UMC["UserManagementController"]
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
            ES["EscalationService"]
            RS["ReportingService"]
            SCH["SlaNotificationScheduler"]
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
        PG["PostgreSQL 16<br/>(Docker Compose)"]
        H2["H2 Database<br/>(Test)"]
    end

    Browser -->|HTTP| RL
    RL --> SC
    SC --> XF
    XF --> Controllers
    Controllers -->|Model| TC
    TC -->|HTML| Browser

    AC --> US
    DBC --> SRS
    PC --> US
    UMC --> US
    RC --> RS
    RC --> ES
    RC --> ALS
    SRC --> SRS
    NC --> NS
    SRC --> CMS

    SRS --> STS
    SRS --> SLAS
    SRS --> NS
    SRS --> ALS
    CMS --> ALS
    CMS --> NS
    SCH --> SRS
    ES --> ALS
    ES --> NS
    US --> ALS
    ES --> SRR
    RS --> SRR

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
        US["CustomUserDetailsService"]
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
