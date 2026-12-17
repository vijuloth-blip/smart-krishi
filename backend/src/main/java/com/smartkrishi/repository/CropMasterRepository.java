package com.smartkrishi.repository;

import com.smartkrishi.entity.CropMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CropMasterRepository extends JpaRepository<CropMaster, Long> {
    List<CropMaster> findByActiveTrueOrderByCropNameAsc();
    boolean existsByCropNameIgnoreCase(String cropName);
}
