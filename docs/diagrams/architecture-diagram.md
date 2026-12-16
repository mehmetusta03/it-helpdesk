# Mimari Diyagramı (Architecture / Component Diagram)

## Katmanlı Mimari (Layered Architecture)

```mermaid
graph TB
    subgraph Client["İstemci Katmanı (Client Layer)"]
        Browser["Web Tarayıcı"]
    end

    subgraph Presentation["Sunum Katmanı (Presentation Layer)"]
        TC["Thymeleaf Şablonları"]
        SC["Spring Security<br/>Filter Chain"]
        subgraph Controllers["Controller'lar"]
            AC["AuthController"]
            DBC["DashboardController"]
            SRC["ServiceRequestController"]
            NC["NotificationController"]
            CC["CommentController"]
        end
    end

    subgraph Business["İş Mantığı Katmanı (Business Layer)"]
        subgraph Services["Servisler"]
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

    subgraph Data["Veri Erişim Katmanı (Data Access Layer)"]
        subgraph Repositories["Repository'ler (Spring Data JPA)"]
            UR["UserRepository"]
            SRR["ServiceRequestRepository"]
            ALR["AuditLogRepository"]
            NR["NotificationRepository"]
            CR["CommentRepository"]
        end
    end

    subgraph Database["Veritabanı Katmanı"]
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

## Bileşen Bağımlılıkları

```mermaid
graph LR
    subgraph Core["Çekirdek Bileşenler"]
        SRS["ServiceRequestService"]
        STS["StatusTransitionService"]
        SLAS["SlaService"]
    end

    subgraph Support["Destek Bileşenleri"]
        NS["NotificationService"]
        CMS["CommentService"]
        ALS["AuditLogService"]
    end

    subgraph Security["Güvenlik"]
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
