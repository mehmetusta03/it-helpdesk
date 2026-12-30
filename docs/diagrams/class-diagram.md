# Class Diagram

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
        +getId() Long
        +getUsername() String
        +getRole() Role
    }

    class ServiceRequest {
        -Long id
        -RequestCategory category
        -String description
        -RequestStatus status
        -Priority priority
        -SlaStatus slaStatus
        -LocalDateTime slaDeadline
        -LocalDateTime slaStartedAt
        -String resolutionNotes
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
        -LocalDateTime resolvedAt
        -LocalDateTime closedAt
        -int reopenCount
        -long version
        -User requester
        -User assignedTechnician
        +getId() Long
        +getStatus() RequestStatus
        +getPriority() Priority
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
    }

    class Priority {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
        CRITICAL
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
        ROLE_CHANGED
        PRIORITY_CHANGED
    }

    class DeadlineChoice {
        <<enumeration>>
        KEEP
        RESTART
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
    User "1" -- "*" ServiceRequest : assignedTechnician
    User "1" -- "*" AuditLog : performedBy
    User "1" -- "*" Notification : recipient
    User "1" -- "*" Comment : author
    ServiceRequest "1" -- "*" Notification : relatedRequest
    ServiceRequest "1" -- "*" Comment : serviceRequest
    ServiceRequest --> RequestStatus
    ServiceRequest --> Priority
    ServiceRequest --> RequestCategory
    ServiceRequest --> SlaStatus
    AuditLog --> AuditAction
    Notification --> NotificationType
    User --> Role
```

## Service Layer

The diagrams show the most important operations, not every method.

```mermaid
classDiagram
    class ServiceRequestService {
        +createRequest(description, category, priority, requester) ServiceRequest
        +getVisibleTo(id, viewer) ServiceRequest
        +getAvailableTransitions(request, user) List~RequestStatus~
        +changeStatus(requestId, newStatus, userRole, performedBy) ServiceRequest
        +assignTechnician(requestId, technicianId, managerRole, manager) ServiceRequest
        +changePriority(requestId, newPriority, deadlineChoice, manager) ServiceRequest
        +addResolutionNotes(requestId, notes, author) ServiceRequest
        +refreshSlaStatuses() void
    }

    class StatusTransitionService {
        +validateTransition(current, target, userRole) void
        +validateActor(request, target, actor) void
        +mayMoveTo(request, target, actor) boolean
        +needsManagerToReopen(request, actor) boolean
        +mayWriteResolution(request, actor) boolean
        +mayView(request, viewer) boolean
        +validateAssignment(userRole) void
    }

    class SlaService {
        +calculateDeadline(createdAt, priority) LocalDateTime
        +evaluateSlaStatus(request, now) SlaStatus
    }

    class UserService {
        +register(username, password, fullName) User
        +createFirstManager(username, password) User
        +changeRole(userId, newRole, manager) User
        +updateProfile(...) void
        +changePassword(...) void
    }

    class NotificationService {
        +createNotification(...) Notification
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
        Sends an email after a notification is saved
    }

    class CommentService {
        +addComment(request, author, content, internal) Comment
        +getCommentsForRequest(request, viewerRole) List~Comment~
        +deleteComment(commentId, requestingUser) void
    }

    class EscalationService {
        +runEscalationCheck(systemUser) int
        +checkAndEscalate(request, systemUser) boolean
        +escalatePriority(request, performedBy, reason) boolean
    }

    class ReportingService {
        +getAverageCycleTime() double
        +getAverageLeadTime() double
        +getThroughput(start, end) long
        +getCurrentWip() int
        +getSlaComplianceRate() double
    }

    class AuditLogService {
        +log(action, entityType, entityId, oldValue, newValue, details, performedBy) AuditLog
        +getLogsForEntity(entityType, entityId) List~AuditLog~
        +getAllPaged(pageable) Page~AuditLog~
    }

    class SlaNotificationScheduler {
        +refresh() void
    }

    ServiceRequestService --> StatusTransitionService
    ServiceRequestService --> SlaService
    ServiceRequestService --> AuditLogService
    ServiceRequestService --> NotificationService
    CommentService --> NotificationService
    CommentService --> AuditLogService
    EscalationService --> AuditLogService
    EscalationService --> NotificationService
    UserService --> AuditLogService
    SlaNotificationScheduler --> ServiceRequestService
    NotificationService ..> NotificationEmailService : event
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
        +dashboard(...) String
        +kanbanBoard(...) String
    }

    class ServiceRequestController {
        +newRequestForm(...) String
        +createRequest(...) String
        +requestDetail(...) String
        +changeStatus(...) String
        +assignTechnician(...) String
        +changePriority(...) String
        +addComment(...) String
        +deleteComment(...) String
        +addResolutionNotes(...) String
    }

    class NotificationController {
        +listNotifications(...) String
        +updateEmail(...) String
        +markAsRead(...) String
        +markAllAsRead(...) String
        +deleteNotification(...) String
    }

    class ProfileController {
        +profile(...) String
        +updateProfile(...) String
        +changePassword(...) String
    }

    class ReportController {
        +reportsDashboard(...) String
        +auditLog(...) String
        +runEscalation(...) String
    }

    class UserManagementController {
        +users(...) String
        +changeRole(...) String
    }

    AuthController --> UserService
    DashboardController --> ServiceRequestService
    DashboardController --> NotificationService
    ServiceRequestController --> ServiceRequestService
    ServiceRequestController --> CommentService
    ServiceRequestController --> AuditLogService
    NotificationController --> NotificationService
    NotificationController --> UserService
    ProfileController --> UserService
    ProfileController --> NotificationService
    ReportController --> ReportingService
    ReportController --> EscalationService
    ReportController --> AuditLogService
    UserManagementController --> UserService
```
