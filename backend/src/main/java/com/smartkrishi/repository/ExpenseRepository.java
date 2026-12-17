package com.smartkrishi.repository;

import com.smartkrishi.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByFarmerIdOrderByExpenseDateDesc(Long farmerId);
    List<Expense> findByCropRecordIdOrderByExpenseDateDesc(Long cropRecordId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.farmer.id = :farmerId")
    BigDecimal sumAmountByFarmerId(@Param("farmerId") Long farmerId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.cropRecord.id = :cropRecordId")
    BigDecimal sumAmountByCropRecordId(@Param("cropRecordId") Long cropRecordId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e")
    BigDecimal sumAllExpenses();

    @Query("SELECT e.category.name, COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.farmer.id = :farmerId GROUP BY e.category.name")
    List<Object[]> sumByCategoryForFarmer(@Param("farmerId") Long farmerId);
}
