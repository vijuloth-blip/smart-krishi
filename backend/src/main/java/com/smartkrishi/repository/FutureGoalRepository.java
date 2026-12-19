package com.smartkrishi.repository;

import com.smartkrishi.entity.FutureGoal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FutureGoalRepository extends JpaRepository<FutureGoal, Long> {
    List<FutureGoal> findByFarmerIdOrderByTargetYearAscCreatedAtDesc(Long farmerId);
    List<FutureGoal> findByFarmId(Long farmId);
    List<FutureGoal> findAllByOrderByTargetYearAscCreatedAtDesc();
}
