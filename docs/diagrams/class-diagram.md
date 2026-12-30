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

```mermaid
classDiagram
    class ServiceRequestService {
        -ServiceRequestRepository requestRepository
        -UserRepository userRepository
        -StatusTransitionService transitionService
        -SlaService slaService
        -AuditLogService auditLogService
        -NotificationService notificationService
        +createRequest(description, category, priority, requester) ServiceRequest
        +changeStatus(requestId, newStatus, role, user) ServiceRequest
        +assignTechnician(requestId, technicianId, manager) ServiceRequest
        +getById(id) ServiceRequest
        +getAllRequests() List~ServiceRequest~
    }

    class NotificationService {
        -NotificationRepository notificationRepository
        +notifyStatusChange(request, oldStatus) void
        +notifyAssignment(request) void
        +notifySlaWarning(request) void
        +notifySlaBreach(request) void
        +notifyPriorityEscalation(request, oldPriority) void
        +markAsRead(notificationId, recipient) Notification
        +deleteNotification(notificationId, recipient) void
        +markAllAsRead(user) void
        +getUnreadCount(user) long
    }

    class CommentService {
        -CommentRepository commentRepository
        -AuditLogService auditLogService
        -NotificationService notificationService
        +addComment(content, internal, author, request) Comment
        +getCommentsForRequest(request, viewerRole) List~Comment~
        +deleteComment(commentId, user) void
    }

    class SlaService {
        +calculateDeadline(priority, createdAt) LocalDateTime
        +checkSlaStatus(request) SlaStatus
    }

    class StatusTransitionService {
        +isValidTransition(from, to) boolean
        +validateRoleForTransition(role, to) void
    }

    class EscalationService {
        -ServiceRequestRepository requestRepository
        -SlaService slaService
        -AuditLogService auditLogService
        +runEscalation() EscalationResult
    }

    class ReportingService {
        -ServiceRequestRepository requestRepository
        +calculateCycleTime(request) Duration
        +calculateLeadTime(request) Duration
        +getCurrentWip() long
        +getSlaComplianceRate() double
    }

    class AuditLogService {
        -AuditLogRepository auditLogRepository
        +log(action, entityType, entityId, oldVal, newVal, user) AuditLog
        +getLogsForEntity(entityType, entityId) List~AuditLog~
    }

    ServiceRequestService --> NotificationService
    ServiceRequestService --> StatusTransitionService
    ServiceRequestService --> SlaService
    ServiceRequestService --> AuditLogService
    CommentService --> NotificationService
    CommentService --> AuditLogService
    EscalationService --> SlaService
    EscalationService --> AuditLogService
```

## Controller Layer

```mermaid
classDiagram
    class DashboardController {
        -ServiceRequestService requestService
        -NotificationService notificationService
        +dashboard(model, principal) String
    }

    class ServiceRequestController {
        -ServiceRequestService requestService
        -UserService userService
        -CommentService commentService
        +newRequest(model) String
        +createRequest(form, principal) String
        +requestDetail(id, model, principal) String
        +changeStatus(id, status, principal) String
        +assignTechnician(id, techId, principal) String
        +addComment(id, content, internal, principal) String
    }

    class NotificationController {
        -NotificationService notificationService
        +listNotifications(model, principal) String
        +markAsRead(id, principal) String
        +markAllAsRead(principal) String
        +deleteNotification(id, principal) String
    }

    class ReportController {
        -ReportingService reportingService
        -EscalationService escalationService
        -AuditLogService auditLogService
        +reports(model) String
        +auditLog(model) String
        +runEscalation() String
    }

    class AuthController {
        -UserService userService
        +loginPage() String
        +registerPage(model) String
        +register(form) String
    }

    DashboardController --> ServiceRequestService
    DashboardController --> NotificationService
    ServiceRequestController --> ServiceRequestService
    ServiceRequestController --> CommentService
    NotificationController --> NotificationService
    ReportController --> ReportingService
    ReportController --> EscalationService
    ReportController --> AuditLogService
    AuthController --> UserService
```
