package com.shopsphere.repository;

import com.shopsphere.entity.ReturnRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {
    List<ReturnRequest> findByUserIdOrderByRequestedAtDesc(Long userId);
}
