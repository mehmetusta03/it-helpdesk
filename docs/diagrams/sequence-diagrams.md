# Sequence Diagrams

The application renders HTML. A successful or rejected POST request answers with a redirect (302), and the next page shows a
success or error message.

## 1. Service Request Lifecycle

```mermaid
sequenceDiagram
    actor E as Employee
    actor M as Manager
    actor T as Assigned technician
    participant C as ServiceRequestController
    participant S as ServiceRequestService
    participant V as StatusTransitionService
    participant L as SlaService
    participant A as AuditLogService
    participant N as NotificationService

    E->>C: POST /requests/new
    C->>S: createRequest(description, category, priority, requester)
    S->>L: calculateDeadline(createdAt, priority)
    L-->>S: SLA deadline
    S->>S: set first response deadline
    S->>S: save request (OPEN)
    S->>A: log(REQUEST_CREATED)
    S-->>C: request
    C-->>E: 302 /dashboard

    M->>C: POST /requests/{id}/assign
    C->>S: assignTechnician(id, technicianId, ...)
    S->>V: validateAssignment(MANAGER)
    S->>S: save technician (status stays OPEN)
    S->>A: log(TECHNICIAN_ASSIGNED)
    S->>N: notifyAssignment(request, technician)
    C-->>M: 302 /requests/{id}

    T->>C: POST /requests/{id}/status (IN_PROGRESS)
    C->>S: changeStatus(...)
    S->>S: record first response
    S->>A: log(STATUS_CHANGED)
    S->>N: notifyStatusChange(...)
    C-->>T: 302 /requests/{id}

    T->>C: POST /requests/{id}/resolve (note)
    C->>S: addResolutionNotes(...)
    S->>A: log(RESOLUTION_ADDED)
    C-->>T: 302 /requests/{id}

    T->>C: POST /requests/{id}/status (RESOLVED)
    C->>S: changeStatus(...)
    S->>L: evaluateSlaStatus(request, now)
    L-->>S: MET or BREACHED
    S->>A: log(STATUS_CHANGED)
    S->>N: notifyStatusChange(...)
    C-->>T: 302 /requests/{id}

    E->>C: POST /requests/{id}/status (CLOSED)
    C->>S: changeStatus(...)
    S->>S: set closing time
    S->>A: log(STATUS_CHANGED)
    S->>N: notifyStatusChange(...)
    C-->>E: 302 /requests/{id}
```

## 2. Rejected Status Change (failure path)

```mermaid
sequenceDiagram
    actor U as User
    participant C as ServiceRequestController
    participant S as ServiceRequestService
    participant V as StatusTransitionService

    U->>C: POST /requests/{id}/status (target)
    C->>S: changeStatus(...)
    S->>V: validateTransition, validateActor, validateConditions
    alt Transition is not valid
        V-->>S: InvalidTransitionException
    else User is not the responsible person or a manager
        V-->>S: UnauthorizedActionException
    else RESOLVED without a note, or fourth reopening
        V-->>S: InvalidTransitionException
    end
    S-->>C: exception, nothing is saved
    Note over C,S: No audit record and no notification
    C-->>U: 302 with error message, status unchanged
```

## 3. Notification Flow

```mermaid
sequenceDiagram
    participant S as ServiceRequestService
    participant N as NotificationService
    participant R as NotificationRepository
    participant M as NotificationEmailService
    participant C as NotificationController
    actor U as User

    S->>N: notifyStatusChange(request, old, new)
    N->>R: save(notification, read=false)
    opt Recipient turned email on
        N-->>M: event, delivered after commit
        M->>M: send, or log the SMTP error
    end

    U->>C: GET /notifications
    C->>N: getNotificationsForUserPaged(user, page)
    N->>R: find by recipient
    C-->>U: notification list

    U->>C: POST /notifications/{id}/read
    C->>N: markAsRead(id, signed-in user)
    N->>R: find by id and recipient
    alt Own notification
        N->>R: save(read=true, readAt=now)
        C-->>U: 302, marked as read
    else Missing or foreign notification
        N-->>C: generic "not found" error
        C-->>U: 302 with error message, nothing changed
    end
```

## 4. Comment and Internal Note Flow

```mermaid
sequenceDiagram
    actor U as User
    participant C as ServiceRequestController
    participant CS as CommentService
    participant A as AuditLogService
    participant N as NotificationService

    U->>C: POST /requests/{id}/comments (content, internal)
    alt Employee, and the request belongs to someone else
        C-->>U: 302 /dashboard with error message, nothing is saved
    else Employee sends internal=true
        C->>CS: addComment(...)
        CS-->>C: error
        C-->>U: 302 with error message
    else Allowed
        C->>CS: addComment(request, author, content, internal)
        CS->>CS: save comment, record first response if it is one
        CS->>A: log(COMMENT_ADDED)
        alt Public comment
            CS->>N: notify requester and technician, except the author
        else Internal note
            CS->>N: notify assigned technician, except the author
        end
        C-->>U: 302 /requests/{id}
    end

    U->>C: GET /requests/{id}
    C->>CS: getCommentsForRequest(request, role)
    alt EMPLOYEE
        CS-->>C: public comments only
    else TECHNICIAN or MANAGER
        CS-->>C: public comments and internal notes
    end
    C-->>U: detail page
```

## 5. Sign-in Flow

```mermaid
sequenceDiagram
    actor U as User
    participant SS as Spring Security
    participant D as CustomUserDetailsService
    participant R as UserRepository

    U->>SS: POST /login (user name, password, CSRF token)
    SS->>D: loadUserByUsername(username)
    D->>R: findByUsername(username)
    R-->>D: user, or nothing
    D-->>SS: UserDetails with BCrypt hash and role
    SS->>SS: compare password with hash
    alt Correct
        SS-->>U: 302 /dashboard, session opened
    else Wrong password or unknown user
        SS-->>U: 302 /login?error
    end
```
