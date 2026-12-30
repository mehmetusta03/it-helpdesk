# IT Help Desk & Service Request Workflow

**Software Engineering Course — Fall 2026 Semester Project**
Manisa Celal Bayar University — Computer Engineering

## Team (Group 4 / Team 37)

| Name | Student ID |
|---|---|
| Burakhan Gültoplar | 220315020 |
| Mehmet Usta | 220315026 |
| Utku Yüksel | 220315027 |
| Ruhi Ensar Baştopçu | 220315055 |

## About

A web-based IT Help Desk system for managing service requests using the **Kanban** methodology. Employees submit requests, technicians handle them, and managers oversee the workflow with SLA tracking and role-based authorization.

## Tech Stack

- **Backend:** Java 17, Spring Boot 3.5.16
- **Frontend:** Thymeleaf (server-side rendered)
- **Database:** PostgreSQL 16 (production), H2 (tests)
- **Build:** Maven, JaCoCo code coverage
- **CI:** GitHub Actions
- **Deploy:** Docker + Docker Compose

## Quick Start

```bash
# Clone
git clone https://github.com/mehmetusta03/it-helpdesk.git
cd it-helpdesk

# Run with Docker
docker-compose up --build

# Or run locally (requires PostgreSQL)
mvn spring-boot:run
```

Application runs at `http://localhost:8080`

## Project Methodology

- **Kanban** with WIP limits and flow metrics
- **TDD** (Red-Green-Refactor)
- 6-week iterative development cycle

## Key Features

- Service request lifecycle (OPEN → IN_PROGRESS → RESOLVED → CLOSED)
- SLA tracking with priority-based deadlines (Critical: 4h, High: 8h, Medium: 24h, Low: 72h)
- Role-based access control (Employee, Technician, Manager)
- Kanban board visualization
- Request categorization (Hardware, Software, Access, Network)

## API dokümantasyonu (Swagger)

Uygulamaya giriş yaptıktan sonra `http://localhost:8080/swagger-ui.html` adresinden tüm endpoint'ler
incelenebilir. Ayrıntılar: [docs/api.md](docs/api.md).

## E-posta bildirimleri

Spring Mail varsayılan olarak kapalıdır. Docker Compose kullanıyorsanız
`.env.example` dosyasındaki e-posta ayarlarını `.env` dosyanıza ekleyin.
Maven ile çalıştırırken aynı değişkenleri uygulamanın ortamında tanımlayın.

1. `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME` ve
   `SPRING_MAIL_PASSWORD` değerlerini SMTP sunucunuza göre ayarlayın.
   Varsayılan olarak 587 numaralı port, kimlik doğrulama ve STARTTLS kullanılır.
2. `HELPDESK_MAIL_FROM` değerini izin verilen gönderici adresiyle değiştirin.
   `HELPDESK_MAIL_ENABLED=true` ayarlayıp uygulamayı yeniden başlatın.
3. **Bildirimler** sayfasında kendi e-posta adresinizi kaydedin.
   Gönderimi durdurmak için alanı boşaltıp kaydedin.

E-postada olay türü ve varsa talep numarası yer alır. Talep açıklamaları ve
yorumlar uygulamada kalır. Gönderim veritabanı işlemi tamamlandıktan sonra
denenir. SMTP hatasında uygulama içi bildirim korunur ve otomatik tekrar yapılmaz.

Aktif taleplerin SLA durumu varsayılan olarak dakikada bir kontrol edilir.
Kontrol aralığı `helpdesk.sla.refresh-ms` ile milisaniye cinsinden ayarlanabilir.
Risk ve ihlal bildirimleri ilgili duruma geçildiğinde atanmış teknisyene iletilir.
