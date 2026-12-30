# Sequence Diagrams

## 1. Service Request Lifecycle

```mermaid
sequenceDiagram
    actor E as Employee
    actor M as Manager
    actor T as Technician
    participant C as ServiceRequestController
    participant S as ServiceRequestService
    participant V as StatusTransitionService
    participant L as SlaService
    participant A as AuditLogService
    participant N as NotificationService

    E->>C: POST /requests/new
    C->>S: createRequest(description, category, priority, requester)
    S->>L: calculateDeadline(now, priority)
    S->>A: log(REQUEST_CREATED)
    C-->>E: redirect

    M->>C: POST /requests/{id}/assign
    C->>S: assignTechnician(id, technicianId, role, manager)
    S->>V: validateAssignment(role)
    S->>A: log(TECHNICIAN_ASSIGNED)
    S->>N: notifyAssignment(request, technician)
    C-->>M: redirect
    Note over S: The status stays OPEN

    T->>C: POST /requests/{id}/status (IN_PROGRESS)
    C->>S: changeStatus(id, IN_PROGRESS, role, technician)
    S->>V: validateTransition, validateActor
    S->>A: log(STATUS_CHANGED)
    S->>N: notifyStatusChange(request, OPEN, IN_PROGRESS)

    T->>C: POST /requests/{id}/resolve (resolution note)
    C->>S: addResolutionNotes(id, notes, technician)
    T->>C: POST /requests/{id}/status (RESOLVED)
    C->>S: changeStatus(id, RESOLVED, role, technician)
    S->>V: validateTransition, validateActor
    alt No resolution note
        S-->>C: InvalidTransitionException
    else Note is present
        S->>L: evaluateSlaStatus(request, now)
        S->>A: log(STATUS_CHANGED)
        S->>N: notifyStatusChange(request, IN_PROGRESS, RESOLVED)
    end

    E->>C: POST /requests/{id}/status (CLOSED or REOPENED)
    C->>S: changeStatus(id, target, role, employee)
    S->>V: validateTransition, validateActor
    Note over S: A form from an outdated page is rejected
    Note over S: After three times only a manager can choose REOPENED
    S->>A: log(STATUS_CHANGED or REQUEST_REOPENED)
    S->>N: notifyStatusChange(request, RESOLVED, target)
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
    actor U as User
    participant C as ServiceRequestController
    participant R as ServiceRequestService
    participant CS as CommentService
    participant A as AuditLogService
    participant N as NotificationService

    U->>C: POST /requests/{id}/comments (content, internal)
    C->>R: getVisibleTo(id, user)
    C->>CS: addComment(request, author, content, internal)
    alt Internal note by an employee
        CS-->>C: rejected
    else Allowed
        CS->>A: log(COMMENT_ADDED)
        CS->>N: createNotification for the technician and, if public, the requester
        Note over CS,N: The author gets no notification
    end
    C-->>U: redirect

    U->>C: GET /requests/{id}
    C->>CS: getCommentsForRequest(request, role)
    CS-->>C: employees get public comments only
    C-->>U: request page
```

## 4. User Authentication Flow

```mermaid
sequenceDiagram
    actor U as User
    participant F as RateLimitFilter
    participant S as Spring Security
    participant D as CustomUserDetailsService
    participant DB as Database

    U->>F: POST /login (username, password)
    alt Too many attempts
        F-->>U: 429 Too Many Requests
    else Within the limit
        F->>S: continue
        S->>D: loadUserByUsername(username)
        D->>DB: find user
        DB-->>D: user
        D-->>S: UserDetails
        S->>S: compare with the BCrypt hash
        alt Correct
            S-->>U: redirect to /dashboard
        else Wrong
            S-->>U: redirect to /login?error
        end
    end
```

## 5. Manual Priority Change

```mermaid
sequenceDiagram
    actor M as Manager
    participant C as ServiceRequestController
    participant S as ServiceRequestService
    participant L as SlaService
    participant A as AuditLogService

    M->>C: POST /requests/{id}/priority (priority, KEEP or RESTART)
    C->>S: changePriority(id, priority, choice, manager)
    alt Not a manager, request finished, or same priority
        S-->>C: rejected
    else KEEP
        S->>A: log(PRIORITY_CHANGED, "deadline kept")
    else RESTART
        S->>L: calculateDeadline(now, priority)
        S->>L: evaluateSlaStatus(request, now)
        S->>A: log(PRIORITY_CHANGED, previous deadline and status)
    end
    C-->>M: redirect
```
