# Sequence Diagrams

## 1. Service Request Lifecycle

```mermaid
sequenceDiagram
    actor E as Employee
    actor T as Technician
    actor M as Manager
    participant C as Controller
    participant SRS as ServiceRequestService
    participant STS as StatusTransitionService
    participant SLA as SlaService
    participant NS as NotificationService
    participant ALS as AuditLogService
    participant DB as PostgreSQL

    E->>C: POST /requests (create request)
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

    M->>C: PUT /requests/{id}/assign (assign technician)
    C->>SRS: assignTechnician(id, techId)
    SRS->>STS: validateTransition(OPEN → IN_PROGRESS)
    STS-->>SRS: valid
    SRS->>DB: update(request) [status=IN_PROGRESS]
    SRS->>ALS: log(TECHNICIAN_ASSIGNED)
    SRS->>NS: notifyAssignment(request, tech)
    NS->>DB: save(notification)
    SRS-->>C: updated request
    C-->>M: 200 OK

    T->>C: PUT /requests/{id}/resolve (resolve)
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

    E->>C: PUT /requests/{id}/close (close)
    C->>SRS: closeRequest(id)
    SRS->>STS: validateTransition(RESOLVED → CLOSED)
    SRS-->>C: updated request [status=CLOSED]
    C-->>E: 200 OK
```

## 2. Notification Flow

```mermaid
sequenceDiagram
    participant SRS as ServiceRequestService
    participant NS as NotificationService
    participant DB as PostgreSQL
    participant UI as Thymeleaf UI
    actor U as User

    SRS->>NS: createNotification(type, recipient, request)
    NS->>NS: buildTitle(type)
    NS->>NS: buildMessage(type, request)
    NS->>DB: save(notification) [read=false]
    NS-->>SRS: notification saved

    U->>UI: Click notification icon
    UI->>NS: getUnreadNotifications(userId)
    NS->>DB: SELECT * WHERE recipient_id=? AND read=false
    DB-->>NS: notifications[]
    NS-->>UI: unread notification list
    UI-->>U: Display notification list

    U->>UI: Mark notification as read
    UI->>NS: markAsRead(notificationId, authenticatedRecipient)
    NS->>DB: SELECT WHERE id=? AND recipient_id=?
    alt Owned notification
        NS->>DB: UPDATE read=true, read_at=now()
        NS-->>UI: success
        UI-->>U: Notification marked as read
    else Missing or foreign notification
        NS-->>UI: generic not-found error (no mutation)
        UI-->>U: Notification not found
    end
```

## 3. Comment and Internal Note Flow

```mermaid
sequenceDiagram
    actor E as Employee
    actor T as Technician
    participant C as CommentController
    participant CS as CommentService
    participant NS as NotificationService
    participant ALS as AuditLogService
    participant DB as PostgreSQL

    E->>C: POST /requests/{id}/comments (add comment)
    C->>CS: addComment(requestId, content, internal=false, author)
    CS->>DB: save(comment) [internal=false]
    CS->>ALS: log(COMMENT_ADDED)
    CS->>NS: notifyNewComment(comment)
    CS-->>C: Comment
    C-->>E: 201 Created

    T->>C: POST /requests/{id}/comments (internal note)
    C->>CS: addComment(requestId, content, internal=true, author)
    CS->>DB: save(comment) [internal=true]
    CS->>ALS: log(INTERNAL_NOTE_ADDED)
    CS-->>C: Comment
    C-->>T: 201 Created

    Note over E,DB: Internal notes are visible only to TECHNICIAN and MANAGER roles

    E->>C: GET /requests/{id}/comments
    C->>CS: getComments(requestId, userRole=EMPLOYEE)
    CS->>DB: SELECT * WHERE internal=false
    DB-->>CS: public comments only
    CS-->>C: filtered comments
    C-->>E: Public comments only

    T->>C: GET /requests/{id}/comments
    C->>CS: getComments(requestId, userRole=TECHNICIAN)
    CS->>DB: SELECT * (all comments)
    DB-->>CS: all comments including internal
    CS-->>C: all comments
    C-->>T: Public comments + internal notes
```

## 4. User Authentication Flow

```mermaid
sequenceDiagram
    actor U as User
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
    alt Success
        SS-->>LC: Authentication success
        LC->>LC: Create session
        LC-->>U: 302 Redirect → /dashboard
    else Failure
        SS-->>LC: Authentication failed
        LC-->>U: 302 Redirect → /login?error
    end
```
