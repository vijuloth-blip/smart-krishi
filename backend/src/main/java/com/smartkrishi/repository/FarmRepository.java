package com.smartkrishi.repository;

import com.smartkrishi.entity.Farm;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FarmRepository extends JpaRepository<Farm, Long> {
    List<Farm> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    long countByFarmerId(Long farmerId);
}
