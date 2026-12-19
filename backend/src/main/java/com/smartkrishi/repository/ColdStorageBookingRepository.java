package com.smartkrishi.repository;

import com.smartkrishi.entity.ColdStorageBooking;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ColdStorageBookingRepository extends JpaRepository<ColdStorageBooking, Long> {
    List<ColdStorageBooking> findByGoalIdOrderByCreatedAtDesc(Long goalId);
    Optional<ColdStorageBooking> findFirstByGoalIdOrderByCreatedAtDesc(Long goalId);
    List<ColdStorageBooking> findAllByOrderByCreatedAtDesc();
}
