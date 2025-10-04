package com.pawsome.rescue.features.inventory.repository;

import com.pawsome.rescue.features.inventory.entity.Requisition;
import com.pawsome.rescue.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RequisitionRepository extends JpaRepository<Requisition, Long> {
    List<Requisition> findByStatus(Requisition.RequestStatus status);
    long countByStatus(Requisition.RequestStatus status);

    // Add this method
    List<Requisition> findByUserAndStatusIn(User user, List<Requisition.RequestStatus> statuses);
}