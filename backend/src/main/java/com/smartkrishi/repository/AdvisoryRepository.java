package com.smartkrishi.repository;
import com.smartkrishi.entity.Advisory; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface AdvisoryRepository extends JpaRepository<Advisory,Long>{List<Advisory> findAllByOrderByCreatedAtDesc(); List<Advisory> findByActiveTrueOrderByCreatedAtDesc(); long countByActiveTrue();}
