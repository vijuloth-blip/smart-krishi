package com.smartkrishi.repository;
import com.smartkrishi.entity.FarmerRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface FarmerRequestRepository extends JpaRepository<FarmerRequest,Long> {
    List<FarmerRequest> findByFarmerIdOrderByCreatedAtDesc(Long id);
    List<FarmerRequest> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
