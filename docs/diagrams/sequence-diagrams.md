# Sıralama Diyagramları (Sequence Diagrams)

## 1. Servis Talebi Yaşam Döngüsü

```mermaid
sequenceDiagram
    actor E as Çalışan (Employee)
    actor T as Teknisyen (Technician)
    actor M as Yönetici (Manager)
    participant C as Controller
    participant SRS as ServiceRequestService
    participant STS as StatusTransitionService
    participant SLA as SlaService
    participant NS as NotificationService
    participant ALS as AuditLogService
    participant DB as PostgreSQL

    E->>C: POST /requests (talep oluştur)
    C->>SRS: createRequest(dto, requester)
    SRS->>SLA: calculateDeadline(priority)
    SLA-->>SRS: slaDeadline
    SRS->>DB: save(request) [status=OPEN]
    SRS->>ALS: log(REQUEST_CREATED)
    ALS->>DB: save(auditLog)
    SRS->>NS: notifyNewRequest(request)
    NS->>DB: save(notification)
    SRS-->>C: ServiceRequest
    C-->>E: 201 Created

    M->>C: PUT /requests/{id}/assign (teknisyen ata)
    C->>SRS: assignTechnician(id, techId)
    SRS->>STS: validateTransition(OPEN → IN_PROGRESS)
    STS-->>SRS: valid
    SRS->>DB: update(request) [status=IN_PROGRESS]
    SRS->>ALS: log(TECHNICIAN_ASSIGNED)
    SRS->>NS: notifyAssignment(request, tech)
    NS->>DB: save(notification)
    SRS-->>C: updated request
    C-->>M: 200 OK

    T->>C: PUT /requests/{id}/resolve (çöz)
    C->>SRS: resolveRequest(id, notes)
    SRS->>STS: validateTransition(IN_PROGRESS → RESOLVED)
    STS-->>SRS: valid
    SRS->>SLA: checkSlaStatus(request)
    SLA-->>SRS: MET / BREACHED
    SRS->>DB: update(request) [status=RESOLVED]
    SRS->>ALS: log(STATUS_CHANGED)
    SRS->>NS: notifyResolution(request)
    NS->>DB: save(notification)
    SRS-->>C: updated request
    C-->>T: 200 OK

    E->>C: PUT /requests/{id}/close (kapat)
    C->>SRS: closeRequest(id)
    SRS->>STS: validateTransition(RESOLVED → CLOSED)
    SRS-->>C: updated request [status=CLOSED]
    C-->>E: 200 OK
```

## 2. Bildirim Akışı

```mermaid
sequenceDiagram
    participant SRS as ServiceRequestService
    participant NS as NotificationService
    participant DB as PostgreSQL
    participant UI as Thymeleaf UI
    actor U as Kullanıcı

    SRS->>NS: createNotification(type, recipient, request)
    NS->>NS: buildTitle(type)
    NS->>NS: buildMessage(type, request)
    NS->>DB: save(notification) [read=false]
    NS-->>SRS: notification saved

    U->>UI: Bildirim simgesine tıkla
    UI->>NS: getUnreadNotifications(userId)
    NS->>DB: SELECT * WHERE recipient_id=? AND read=false
    DB-->>NS: notifications[]
    NS-->>UI: unread notification list
    UI-->>U: Bildirim listesi göster

    U->>UI: Bildirimi okundu işaretle
    UI->>NS: markAsRead(notificationId, authenticatedRecipient)
    NS->>DB: SELECT WHERE id=? AND recipient_id=?
    alt Owned notification
        NS->>DB: UPDATE read=true, read_at=now()
        NS-->>UI: success
        UI-->>U: Bildirim okundu olarak güncellendi
    else Missing or foreign notification
        NS-->>UI: generic not-found error (no mutation)
        UI-->>U: Bildirim bulunamadı
    end
```

## 3. Yorum ve Dahili Not Akışı

```mermaid
sequenceDiagram
    actor E as Çalışan
    actor T as Teknisyen
    participant C as CommentController
    participant CS as CommentService
    participant NS as NotificationService
    participant ALS as AuditLogService
    participant DB as PostgreSQL

    E->>C: POST /requests/{id}/comments (yorum ekle)
    C->>CS: addComment(requestId, content, internal=false, author)
    CS->>DB: save(comment) [internal=false]
    CS->>ALS: log(COMMENT_ADDED)
    CS->>NS: notifyNewComment(comment)
    CS-->>C: Comment
    C-->>E: 201 Created

    T->>C: POST /requests/{id}/comments (dahili not)
    C->>CS: addComment(requestId, content, internal=true, author)
    CS->>DB: save(comment) [internal=true]
    CS->>ALS: log(INTERNAL_NOTE_ADDED)
    CS-->>C: Comment
    C-->>T: 201 Created

    Note over E,DB: Dahili notlar sadece TECHNICIAN ve MANAGER rollerine görünür

    E->>C: GET /requests/{id}/comments
    C->>CS: getComments(requestId, userRole=EMPLOYEE)
    CS->>DB: SELECT * WHERE internal=false
    DB-->>CS: public comments only
    CS-->>C: filtered comments
    C-->>E: Sadece genel yorumlar

    T->>C: GET /requests/{id}/comments
    C->>CS: getComments(requestId, userRole=TECHNICIAN)
    CS->>DB: SELECT * (all comments)
    DB-->>CS: all comments including internal
    CS-->>C: all comments
    C-->>T: Genel yorumlar + dahili notlar
```

## 4. Kullanıcı Kimlik Doğrulama Akışı

```mermaid
sequenceDiagram
    actor U as Kullanıcı
    participant LC as LoginController
    participant SS as Spring Security
    participant US as UserService
    participant DB as PostgreSQL

    U->>LC: POST /login (username, password)
    LC->>SS: authenticate(credentials)
    SS->>US: loadUserByUsername(username)
    US->>DB: SELECT * FROM users WHERE username=?
    DB-->>US: User entity
    US-->>SS: UserDetails
    SS->>SS: BCrypt.matches(password, hash)
    alt Başarılı
        SS-->>LC: Authentication success
        LC->>LC: Session oluştur
        LC-->>U: 302 Redirect → /dashboard
    else Başarısız
        SS-->>LC: Authentication failed
        LC-->>U: 302 Redirect → /login?error
    end
```
