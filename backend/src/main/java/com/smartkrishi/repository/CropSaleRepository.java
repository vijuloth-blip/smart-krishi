package com.smartkrishi.repository;

import com.smartkrishi.entity.CropSale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface CropSaleRepository extends JpaRepository<CropSale, Long> {
    List<CropSale> findByFarmerIdOrderBySaleDateDesc(Long farmerId);
    List<CropSale> findByCropRecordIdOrderBySaleDateDesc(Long cropRecordId);
    List<CropSale> findByFarmerIdAndCropRecordIdOrderBySaleDateDesc(Long farmerId, Long cropRecordId);

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0) FROM CropSale s WHERE s.farmer.id = :farmerId")
    BigDecimal sumTotalAmountByFarmerId(@Param("farmerId") Long farmerId);

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0) FROM CropSale s WHERE s.cropRecord.id = :cropRecordId")
    BigDecimal sumTotalAmountByCropRecordId(@Param("cropRecordId") Long cropRecordId);

    @Query("SELECT COALESCE(SUM(s.totalAmount), 0) FROM CropSale s")
    BigDecimal sumAllSales();
}
