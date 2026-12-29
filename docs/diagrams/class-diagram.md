# Class Diagram

The diagrams show the domain entities and the main operations. Getters, setters, constructors and framework classes are
left out.

## Domain Model — Entity Classes

```mermaid
classDiagram
    class User {
        -Long id
        -String username
        -String password
        -String fullName
        -Role role
        -String notificationEmail
        -Boolean emailNotificationsEnabled
    }

    class ServiceRequest {
        -Long id
        -RequestCategory category
        -String description
        -RequestStatus status
        -Priority priority
        -SlaStatus slaStatus
        -LocalDateTime slaDeadline
        -String resolutionNotes
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
        -LocalDateTime resolvedAt
        -LocalDateTime closedAt
        -int reopenCount
        -LocalDateTime responseDeadline
        -LocalDateTime firstRespondedAt
        -User requester
        -User assignedTechnician
        +recordResponse(respondedAt) void
        +incrementReopenCount() void
    }

    class AuditLog {
        -Long id
        -AuditAction action
        -String entityType
        -Long entityId
        -String oldValue
        -String newValue
        -String details
        -User performedBy
        -LocalDateTime performedAt
    }

    class Notification {
        -Long id
        -NotificationType type
        -String title
        -String message
        -boolean read
        -LocalDateTime createdAt
        -LocalDateTime readAt
        -User recipient
        -ServiceRequest relatedRequest
    }

    class Comment {
        -Long id
        -String content
        -boolean internal
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
        -User author
        -ServiceRequest serviceRequest
    }

    class Role {
        <<enumeration>>
        EMPLOYEE
        TECHNICIAN
        MANAGER
    }

    class RequestStatus {
        <<enumeration>>
        OPEN
        IN_PROGRESS
        RESOLVED
        CLOSED
        REOPENED
        +canTransitionTo(target) boolean
    }

    class Priority {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
        CRITICAL
        +getSlaDuration() Duration
        +getResponseDuration() Duration
    }

    class RequestCategory {
        <<enumeration>>
        HARDWARE
        SOFTWARE
        ACCESS
        NETWORK
    }

    class SlaStatus {
        <<enumeration>>
        ON_TRACK
        AT_RISK
        BREACHED
        MET
    }

    class AuditAction {
        <<enumeration>>
        REQUEST_CREATED
        STATUS_CHANGED
        TECHNICIAN_ASSIGNED
        PRIORITY_ESCALATED
        RESOLUTION_ADDED
        SLA_BREACHED
        REQUEST_REOPENED
        COMMENT_ADDED
    }

    class NotificationType {
        <<enumeration>>
        STATUS_CHANGED
        TECHNICIAN_ASSIGNED
        SLA_WARNING
        SLA_BREACHED
        COMMENT_ADDED
        REQUEST_CREATED
        PRIORITY_ESCALATED
    }

    User "1" -- "*" ServiceRequest : requester
    User "0..1" -- "*" ServiceRequest : assignedTechnician
    User "0..1" -- "*" AuditLog : performedBy
    User "1" -- "*" Notification : recipient
    User "1" -- "*" Comment : author
    ServiceRequest "0..1" -- "*" Notification : relatedRequest
    ServiceRequest "1" -- "*" Comment : serviceRequest
    ServiceRequest --> RequestStatus
    ServiceRequest --> Priority
    ServiceRequest --> RequestCategory
    ServiceRequest --> SlaStatus
    AuditLog --> AuditAction
    Notification --> NotificationType
    User --> Role
```

An `AuditLog` refers to a request by `entityType` and `entityId`, not by an object reference, so there is no association
between the two classes.

## Service Layer

```mermaid
classDiagram
    class ServiceRequestService {
        +createRequest(description, category, priority, requester) ServiceRequest
        +getById(id) ServiceRequest
        +getVisibleTo(id, viewer) ServiceRequest
        +changeStatus(requestId, newStatus, userRole, performedBy) ServiceRequest
        +assignTechnician(requestId, technicianId, managerRole, manager) ServiceRequest
        +addResolutionNotes(requestId, notes, author) ServiceRequest
        +getResponseStatus(request) SlaStatus
        +refreshSlaStatuses() void
        +getKanbanBoard(viewer) KanbanBoard
    }

    class StatusTransitionService {
        +validateTransition(current, target, userRole) void
        +validateActor(request, target, actor) void
        +validateConditions(request, target) void
        +validateWorker(request, actor) void
        +canWorkOn(request, actor) boolean
        +allowedTargets(request, actor) List~RequestStatus~
        +validateAssignment(userRole) void
    }

    class SlaService {
        +calculateDeadline(createdAt, priority) LocalDateTime
        +evaluateSlaStatus(request, now) SlaStatus
        +evaluateResponseStatus(request, now) SlaStatus
    }

    class EscalationService {
        +getEscalatedPriority(current) Priority
        +checkAndEscalate(request, systemUser) boolean
        +runEscalationCheck(systemUser) int
        +getRequestsNeedingManagerAttention() List~ServiceRequest~
    }

    class NotificationService {
        +createNotification(type, title, message, recipient, relatedRequest) Notification
        +notifyStatusChange(request, oldStatus, newStatus) void
        +notifyAssignment(request, technician) void
        +notifySlaWarning(request) void
        +notifySlaBreach(request) void
        +notifyPriorityEscalation(request, oldPriority, newPriority) void
        +markAsRead(notificationId, recipient) Notification
        +markAllAsRead(user) void
        +deleteNotification(notificationId, recipient) void
        +getUnreadCount(user) long
    }

    class NotificationEmailService {
        +send(event) void
    }

    class CommentService {
        +addComment(request, author, content, internal) Comment
        +getCommentsForRequest(request, viewerRole) List~Comment~
        +deleteComment(commentId, requestingUser) void
    }

    class ReportingService {
        +calculateCycleTime(request) Double
        +calculateLeadTime(request) Double
        +getThroughput(start, end) long
        +getCurrentWip() int
        +getSlaComplianceRate() double
        +getDashboardSummary() DashboardSummary
    }

    class AuditLogService {
        +log(action, entityType, entityId, oldValue, newValue, details, performedBy) AuditLog
        +getLogsForEntity(entityType, entityId) List~AuditLog~
        +getAll() List~AuditLog~
    }

    class UserService {
        +register(username, password, fullName) User
        +createManager(username, password) User
        +hasManager() boolean
        +changeRole(userId, role, managerUsername) User
        +getAll() List~User~
        +updateProfile(username, fullName, email, emailNotificationsEnabled) void
        +changePassword(username, currentPassword, newPassword, confirmPassword) void
        +getTechnicians() List~User~
    }

    class SlaNotificationScheduler {
        +refresh() void
    }

    class AdminAccountInitializer {
        +run(args) void
    }

    ServiceRequestService --> StatusTransitionService
    ServiceRequestService --> SlaService
    ServiceRequestService --> AuditLogService
    ServiceRequestService --> NotificationService
    EscalationService --> AuditLogService
    EscalationService --> NotificationService
    CommentService --> AuditLogService
    CommentService --> NotificationService
    SlaNotificationScheduler --> ServiceRequestService
    AdminAccountInitializer --> UserService
    NotificationService ..> NotificationEmailService : event after commit
```

## Controller Layer

```mermaid
classDiagram
    class AuthController {
        +loginPage() String
        +registerPage() String
        +register(...) String
    }

    class DashboardController {
        +dashboard(user, page, size, model) String
        +kanbanBoard(user, model) String
    }

    class ServiceRequestController {
        +newRequestForm(model) String
        +createRequest(description, category, priority, ...) String
        +requestDetail(id, ...) String
        +changeStatus(id, status, ...) String
        +assignTechnician(id, technicianId, ...) String
        +addResolutionNotes(id, resolutionNotes, ...) String
        +addComment(id, content, internal, ...) String
        +deleteComment(rid, cid, ...) String
    }

    class NotificationController {
        +listNotifications(user, page, size, model) String
        +updateEmail(principal, email, ...) String
        +markAsRead(id, principal, ...) String
        +markAllAsRead(user, ...) String
        +deleteNotification(id, principal, ...) String
    }

    class ProfileController {
        +profile(principal, model) String
        +updateProfile(principal, fullName, email, ...) String
        +changePassword(principal, currentPassword, newPassword, ...) String
    }

    class ReportController {
        +reportsDashboard(user, model) String
        +auditLog(user, model) String
        +runEscalation(user, ...) String
    }

    class UserController {
        +listUsers(principal, model) String
        +changeRole(id, role, principal, ...) String
    }

    AuthController --> UserService
    UserController --> UserService
    DashboardController --> ServiceRequestService
    DashboardController --> NotificationService
    ServiceRequestController --> ServiceRequestService
    ServiceRequestController --> CommentService
    ServiceRequestController --> StatusTransitionService
    ServiceRequestController --> AuditLogService
    NotificationController --> NotificationService
    ProfileController --> UserService
    ProfileController --> NotificationService
    ReportController --> ReportingService
    ReportController --> EscalationService
    ReportController --> AuditLogService
```

Controllers other than `AuthController` and `UserController` also use `UserService` to load the signed-in user.
