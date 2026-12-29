package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.CommentRepository;
import com.ithelpdesk.repository.ServiceRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ServiceRequestRepository requestRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private NotificationService notificationService;

    private CommentService commentService;

    private User employee;
    private User technician;
    private User manager;
    private ServiceRequest request;

    @BeforeEach
    void setUp() {
        commentService = new CommentService(commentRepository, requestRepository, auditLogService,
                notificationService, Clock.systemDefaultZone());

        employee = new User("emp01", "pass", "Ali Veli", Role.EMPLOYEE);
        employee.setId(1L);

        technician = new User("tech01", "pass", "Ahmet Teknisyen", Role.TECHNICIAN);
        technician.setId(2L);

        manager = new User("mgr01", "pass", "Yönetici Hasan", Role.MANAGER);
        manager.setId(3L);

        request = new ServiceRequest();
        request.setId(100L);
        request.setDescription("Test talebi");
        request.setCategory(RequestCategory.HARDWARE);
        request.setPriority(Priority.MEDIUM);
        request.setStatus(RequestStatus.IN_PROGRESS);
        request.setRequester(employee);
        request.setAssignedTechnician(technician);
    }

    @Test
    void addComment_publicComment_shouldSaveAndAudit() {
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        Comment result = commentService.addComment(request, employee, "Bu bir yorum", false);

        assertNotNull(result);
        assertEquals("Bu bir yorum", result.getContent());
        assertFalse(result.isInternal());
        assertEquals(employee, result.getAuthor());
        verify(commentRepository).save(any(Comment.class));
        verify(auditLogService).log(eq(AuditAction.COMMENT_ADDED), eq("ServiceRequest"),
                eq(100L), isNull(), eq("COMMENT"), anyString(), eq(employee));
    }

    @Test
    void addComment_internalNote_byTechnician_shouldSucceed() {
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(2L);
            return c;
        });

        Comment result = commentService.addComment(request, technician, "Dahili not", true);

        assertNotNull(result);
        assertTrue(result.isInternal());
        assertEquals(technician, result.getAuthor());
    }

    @Test
    void addComment_internalNote_byManager_shouldSucceed() {
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(3L);
            return c;
        });

        Comment result = commentService.addComment(request, manager, "Yönetici notu", true);

        assertNotNull(result);
        assertTrue(result.isInternal());
    }

    @Test
    void addComment_internalNote_byEmployee_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () ->
                commentService.addComment(request, employee, "Gizli not", true));
    }

    @Test
    void addComment_shouldNotifyOtherUsers() {
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(1L);
            return c;
        });

        commentService.addComment(request, employee, "Yorum", false);

        // Should notify technician (not the author employee)
        verify(notificationService).createNotification(
                eq(NotificationType.COMMENT_ADDED), anyString(), anyString(),
                eq(technician), eq(request));
    }

    @Test
    void getCommentsForRequest_asEmployee_shouldReturnOnlyPublic() {
        Comment publicComment = new Comment();
        publicComment.setInternal(false);
        publicComment.setContent("Public");

        when(commentRepository.findByServiceRequestAndInternalFalseOrderByCreatedAtAsc(request))
                .thenReturn(List.of(publicComment));

        List<Comment> result = commentService.getCommentsForRequest(request, Role.EMPLOYEE);
        assertEquals(1, result.size());
        assertFalse(result.get(0).isInternal());
    }

    @Test
    void getCommentsForRequest_asTechnician_shouldReturnAll() {
        Comment publicComment = new Comment();
        publicComment.setInternal(false);
        Comment internalComment = new Comment();
        internalComment.setInternal(true);

        when(commentRepository.findByServiceRequestOrderByCreatedAtAsc(request))
                .thenReturn(Arrays.asList(publicComment, internalComment));

        List<Comment> result = commentService.getCommentsForRequest(request, Role.TECHNICIAN);
        assertEquals(2, result.size());
    }

    @Test
    void getCommentsForRequest_asManager_shouldReturnAll() {
        Comment publicComment = new Comment();
        publicComment.setInternal(false);
        Comment internalComment = new Comment();
        internalComment.setInternal(true);

        when(commentRepository.findByServiceRequestOrderByCreatedAtAsc(request))
                .thenReturn(Arrays.asList(publicComment, internalComment));

        List<Comment> result = commentService.getCommentsForRequest(request, Role.MANAGER);
        assertEquals(2, result.size());
    }

    @Test
    void deleteComment_byAuthor_shouldSucceed() {
        Comment comment = new Comment();
        comment.setId(10L);
        comment.setAuthor(employee);

        when(commentRepository.findById(10L)).thenReturn(Optional.of(comment));

        commentService.deleteComment(10L, employee);

        verify(commentRepository).delete(comment);
    }

    @Test
    void deleteComment_byManager_shouldSucceed() {
        Comment comment = new Comment();
        comment.setId(10L);
        comment.setAuthor(employee);

        when(commentRepository.findById(10L)).thenReturn(Optional.of(comment));

        commentService.deleteComment(10L, manager);

        verify(commentRepository).delete(comment);
    }

    @Test
    void deleteComment_byOtherUser_shouldThrow() {
        Comment comment = new Comment();
        comment.setId(10L);
        comment.setAuthor(employee);

        when(commentRepository.findById(10L)).thenReturn(Optional.of(comment));

        assertThrows(IllegalArgumentException.class, () ->
                commentService.deleteComment(10L, technician));
    }

    @Test
    void deleteComment_notFound_shouldThrow() {
        when(commentRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                commentService.deleteComment(999L, employee));
    }

    @Test
    void getCommentCount_shouldReturnCorrectCount() {
        when(commentRepository.countByServiceRequest(request)).thenReturn(7L);

        long count = commentService.getCommentCount(request);
        assertEquals(7L, count);
    }
}
