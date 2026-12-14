package com.ithelpdesk.repository;

import com.ithelpdesk.model.Comment;
import com.ithelpdesk.model.ServiceRequest;
import com.ithelpdesk.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByServiceRequestOrderByCreatedAtAsc(ServiceRequest serviceRequest);
    List<Comment> findByServiceRequestAndInternalFalseOrderByCreatedAtAsc(ServiceRequest serviceRequest);
    List<Comment> findByAuthorOrderByCreatedAtDesc(User author);
    long countByServiceRequest(ServiceRequest serviceRequest);
}
