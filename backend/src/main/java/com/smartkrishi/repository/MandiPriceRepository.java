package com.smartkrishi.repository;
import com.smartkrishi.entity.MandiPrice; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface MandiPriceRepository extends JpaRepository<MandiPrice,Long>{List<MandiPrice> findTop200ByOrderByPriceDateDescCreatedAtDesc();List<MandiPrice> findTop200ByActiveTrueOrderByPriceDateDescCreatedAtDesc();}
