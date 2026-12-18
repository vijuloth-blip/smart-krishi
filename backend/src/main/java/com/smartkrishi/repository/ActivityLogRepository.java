package com.smartkrishi.repository;

import com.smartkrishi.entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findTop50ByOrderByCreatedAtDesc();
    @Transactional
    long deleteByUserRoleIgnoreCaseAndActionTypeIgnoreCase(String userRole, String actionType);
}
