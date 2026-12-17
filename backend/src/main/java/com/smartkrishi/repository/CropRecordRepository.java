package com.smartkrishi.repository;

import com.smartkrishi.entity.CropRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CropRecordRepository extends JpaRepository<CropRecord, Long> {
    List<CropRecord> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    List<CropRecord> findByFarmIdOrderByCreatedAtDesc(Long farmId);
    long countByFarmerId(Long farmerId);
}
