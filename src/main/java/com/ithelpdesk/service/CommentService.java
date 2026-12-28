package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.CommentRepository;
import com.ithelpdesk.repository.ServiceRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class CommentService {

    private final CommentRepository commentRepository;
    private final ServiceRequestRepository requestRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final Clock clock;

    public CommentService(CommentRepository commentRepository,
                          ServiceRequestRepository requestRepository,
                          AuditLogService auditLogService,
                          NotificationService notificationService,
                          Clock clock) {
        this.commentRepository = commentRepository;
        this.requestRepository = requestRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    // --- Create ---

    public Comment addComment(ServiceRequest request, User author, String content, boolean internal) {
        // Only TECHNICIAN and MANAGER can create internal notes
        if (internal && author.getRole() == Role.EMPLOYEE) {
            throw new IllegalArgumentException("Çalışanlar dahili not ekleyemez.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        Comment comment = new Comment();
        comment.setContent(content);
        comment.setInternal(internal);
        comment.setAuthor(author);
        comment.setServiceRequest(request);
        comment.setCreatedAt(now);

        Comment saved = commentRepository.save(comment);

        if (!internal && isSupportResponse(request, author)) {
            request.recordResponse(now);
            requestRepository.save(request);
        }

        // Audit log
        auditLogService.log(
                AuditAction.COMMENT_ADDED,
                "ServiceRequest", request.getId(),
                null, internal ? "INTERNAL_NOTE" : "COMMENT",
                (internal ? "Internal note" : "Comment") + " added by " + author.getFullName(),
                author
        );

        // Notify relevant users about the comment (not for internal notes to employee)
        notifyAboutComment(saved);

        return saved;
    }

    /** Staff commenting on their own request is not a response from support. */
    private boolean isSupportResponse(ServiceRequest request, User author) {
        return author.getRole() != Role.EMPLOYEE
                && (request.getRequester() == null || !request.getRequester().getId().equals(author.getId()));
    }

    private void notifyAboutComment(Comment comment) {
        ServiceRequest request = comment.getServiceRequest();
        User author = comment.getAuthor();

        if (!comment.isInternal()) {
            // Public comment: notify requester and technician (except the author)
            if (request.getRequester() != null && !request.getRequester().getId().equals(author.getId())) {
                notificationService.createNotification(
                        NotificationType.COMMENT_ADDED,
                        "Yeni yorum: Talep #" + request.getId(),
                        author.getFullName() + " yorum ekledi: " + truncate(comment.getContent(), 80),
                        request.getRequester(), request);
            }
            if (request.getAssignedTechnician() != null && !request.getAssignedTechnician().getId().equals(author.getId())) {
                notificationService.createNotification(
                        NotificationType.COMMENT_ADDED,
                        "Yeni yorum: Talep #" + request.getId(),
                        author.getFullName() + " yorum ekledi: " + truncate(comment.getContent(), 80),
                        request.getAssignedTechnician(), request);
            }
        } else {
            // Internal note: notify technician only (except the author)
            if (request.getAssignedTechnician() != null && !request.getAssignedTechnician().getId().equals(author.getId())) {
                notificationService.createNotification(
                        NotificationType.COMMENT_ADDED,
                        "Dahili not: Talep #" + request.getId(),
                        author.getFullName() + " dahili not ekledi.",
                        request.getAssignedTechnician(), request);
            }
        }
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "...";
    }

    // --- Read ---

    /**
     * Returns comments visible to the given user role.
     * EMPLOYEE sees only public comments.
     * TECHNICIAN and MANAGER see all comments including internal notes.
     */
    public List<Comment> getCommentsForRequest(ServiceRequest request, Role viewerRole) {
        if (viewerRole == Role.EMPLOYEE) {
            return commentRepository.findByServiceRequestAndInternalFalseOrderByCreatedAtAsc(request);
        }
        return commentRepository.findByServiceRequestOrderByCreatedAtAsc(request);
    }

    public long getCommentCount(ServiceRequest request) {
        return commentRepository.countByServiceRequest(request);
    }

    // --- Delete ---

    public void deleteComment(Long commentId, User requestingUser) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Yorum bulunamadı: " + commentId));

        // Only the author or a manager can delete
        if (!comment.getAuthor().getId().equals(requestingUser.getId())
                && requestingUser.getRole() != Role.MANAGER) {
            throw new IllegalArgumentException("Bu yorumu silme yetkiniz yok.");
        }

        commentRepository.delete(comment);
    }
}
