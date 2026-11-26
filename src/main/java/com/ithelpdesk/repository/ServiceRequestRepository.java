package com.ithelpdesk.repository;

import com.ithelpdesk.model.Priority;
import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.ServiceRequest;
import com.ithelpdesk.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {
    List<ServiceRequest> findByStatus(RequestStatus status);
    List<ServiceRequest> findByPriority(Priority priority);
    List<ServiceRequest> findByAssignedTechnician(User technician);
    List<ServiceRequest> findByRequester(User requester);
    List<ServiceRequest> findByStatusAndPriority(RequestStatus status, Priority priority);
}
