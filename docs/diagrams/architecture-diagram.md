# Architecture / Component Diagram

These diagrams match the code structure. Section 7 of the [SRS](../SRS.md) explains the responsibilities and the
architecture decisions.

## Layered Architecture

```mermaid
graph TB
    subgraph Client["Client Layer"]
        Browser["Web browser"]
    end

    subgraph Presentation["Presentation Layer"]
        TC["Thymeleaf templates"]
        SC["Spring Security<br/>filter chain"]
        subgraph Controllers["Controllers"]
            AC["AuthController"]
            PC["ProfileController"]
            DBC["DashboardController"]
            SRC["ServiceRequestController"]
            NC["NotificationController"]
            RC["ReportController"]
            UC["UserController"]
        end
    end

    subgraph Business["Business Layer"]
        SCH["SlaNotificationScheduler"]
        AAI["AdminAccountInitializer<br/>at startup"]
        subgraph Services["Services"]
            US["UserService"]
            SRS["ServiceRequestService"]
            STS["StatusTransitionService"]
            SLAS["SlaService"]
            CMS["CommentService"]
            NS["NotificationService"]
            NES["NotificationEmailService"]
            RS["ReportingService"]
            ES["EscalationService"]
            ALS["AuditLogService"]
        end
    end

    subgraph Data["Data Access Layer (Spring Data JPA)"]
        UR["UserRepository"]
        SRR["ServiceRequestRepository"]
        ALR["AuditLogRepository"]
        NR["NotificationRepository"]
        CR["CommentRepository"]
    end

    subgraph Database["Database Layer"]
        PG[("PostgreSQL 16<br/>development and production")]
        H2[("H2<br/>tests")]
    end

    Browser -->|HTTP| SC
    SC --> Controllers
    Controllers -->|model| TC
    TC -->|HTML| Browser

    AC --> US
    UC --> US
    AAI --> US
    PC --> US
    PC --> NS
    DBC --> SRS
    DBC --> NS
    SRC --> SRS
    SRC --> CMS
    SRC --> ALS
    SRC --> STS
    NC --> NS
    RC --> RS
    RC --> ES
    RC --> ALS

    SCH --> SRS
    SRS --> STS
    SRS --> SLAS
    SRS --> NS
    SRS --> ALS
    CMS --> NS
    CMS --> ALS
    ES --> NS
    ES --> ALS
    NS -.->|event after commit| NES

    US --> UR
    SRS --> SRR
    SRS --> UR
    ES --> SRR
    RS --> SRR
    ALS --> ALR
    NS --> NR
    CMS --> CR
    CMS --> SRR

    Data -->|JPA / Hibernate| PG
    Data -.->|test profile| H2
```

Every controller except `AuthController` and `UserController` also uses `UserService` to load the signed-in user; those arrows are left out to
keep the diagram readable.

## Component Dependencies

```mermaid
graph LR
    subgraph Core["Core components"]
        SRS["ServiceRequestService"]
        STS["StatusTransitionService"]
        SLAS["SlaService"]
        ES["EscalationService"]
    end

    subgraph Support["Supporting components"]
        NS["NotificationService"]
        CMS["CommentService"]
        ALS["AuditLogService"]
    end

    subgraph Security["Security"]
        SC["SecurityConfig"]
        CUD["CustomUserDetailsService"]
    end

    SRS --> STS
    SRS --> SLAS
    SRS --> NS
    SRS --> ALS
    ES --> NS
    ES --> ALS
    CMS --> NS
    CMS --> ALS
    SC --> CUD

    style SRS fill:#4a90d9,color:#fff
    style STS fill:#7ab648,color:#fff
    style SLAS fill:#7ab648,color:#fff
    style ES fill:#7ab648,color:#fff
    style NS fill:#f5a623,color:#fff
    style CMS fill:#f5a623,color:#fff
    style ALS fill:#d0021b,color:#fff
    style SC fill:#9b59b6,color:#fff
    style CUD fill:#9b59b6,color:#fff
```
