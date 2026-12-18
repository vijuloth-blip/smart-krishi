package com.smartkrishi.controller;

import com.smartkrishi.entity.CropRecord;
import com.smartkrishi.entity.CropSale;
import com.smartkrishi.entity.Expense;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.*;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final FarmRepository farmRepository;
    private final CropRecordRepository cropRecordRepository;
    private final ExpenseRepository expenseRepository;
    private final CropSaleRepository cropSaleRepository;
    private final AuthTokenService authTokenService;

    public DashboardController(FarmRepository farmRepository,
                               CropRecordRepository cropRecordRepository,
                               ExpenseRepository expenseRepository,
                               CropSaleRepository cropSaleRepository,
                               AuthTokenService authTokenService) {
        this.farmRepository = farmRepository;
        this.cropRecordRepository = cropRecordRepository;
        this.expenseRepository = expenseRepository;
        this.cropSaleRepository = cropSaleRepository;
        this.authTokenService = authTokenService;
    }

    @GetMapping("/farmer")
    public Map<String, Object> getFarmerDashboard(@RequestHeader("X-Auth-Token") String token) {
        User farmer = authTokenService.requireUser(token);
        Long farmerId = farmer.getId();

        long totalFarms = farmRepository.countByFarmerId(farmerId);
        long totalCrops = cropRecordRepository.countByFarmerId(farmerId);
        BigDecimal totalExpenses = expenseRepository.sumAmountByFarmerId(farmerId);
        BigDecimal totalIncome = cropSaleRepository.sumTotalAmountByFarmerId(farmerId);
        BigDecimal netProfit = totalIncome.subtract(totalExpenses);

        List<Map<String, Object>> expenseByCategory = new ArrayList<>();
        for (Object[] row : expenseRepository.sumByCategoryForFarmer(farmerId)) {
            expenseByCategory.add(Map.of("category", row[0], "amount", row[1]));
        }

        List<CropRecord> crops = cropRecordRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
        List<Map<String, Object>> cropProfitability = new ArrayList<>();
        for (CropRecord c : crops) {
            BigDecimal exp = expenseRepository.sumAmountByCropRecordId(c.getId());
            BigDecimal inc = cropSaleRepository.sumTotalAmountByCropRecordId(c.getId());
            BigDecimal pl = inc.subtract(exp);
            BigDecimal roi = exp.compareTo(BigDecimal.ZERO) > 0
                    ? pl.multiply(BigDecimal.valueOf(100)).divide(exp, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("cropId", c.getId());
            row.put("cropName", c.getCropName());
            row.put("variety", c.getVariety());
            row.put("farmName", c.getFarm().getFarmName());
            row.put("season", c.getSeason());
            row.put("year", c.getSowingDate() == null ? null : c.getSowingDate().getYear());
            row.put("farmId", c.getFarm().getId());
            row.put("areaAcres", c.getCultivatedAreaAcres());
            row.put("status", c.getStatus());
            row.put("growthStage", c.getGrowthStage());
            row.put("expectedHarvestDate", c.getExpectedHarvestDate());
            row.put("totalExpense", exp);
            row.put("totalIncome", inc);
            row.put("profitLoss", pl);
            row.put("roiPercent", roi);
            cropProfitability.add(row);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalFarms", totalFarms);
        response.put("totalCrops", totalCrops);
        response.put("totalExpenses", totalExpenses);
        response.put("totalIncome", totalIncome);
        response.put("netProfit", netProfit);
        response.put("expenseByCategory", expenseByCategory);
        response.put("cropProfitability", cropProfitability);
        response.put("yearlyPerformance", buildYearlyPerformance(farmerId, crops));
        return response;
    }

    private List<Map<String, Object>> buildYearlyPerformance(Long farmerId, List<CropRecord> crops) {
        int currentYear = LocalDate.now().getYear();
        Map<Integer, BigDecimal[]> totals = new TreeMap<>();
        Map<Integer, BigDecimal> areaByYear = new HashMap<>();
        for (int year = currentYear - 4; year <= currentYear; year++) {
            totals.put(year, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO}); // revenue, expenses
            areaByYear.put(year, BigDecimal.ZERO);
        }
        for (CropRecord crop : crops) {
            if (crop.getSowingDate() != null && areaByYear.containsKey(crop.getSowingDate().getYear())) {
                int year = crop.getSowingDate().getYear();
                areaByYear.put(year, areaByYear.get(year).add(crop.getCultivatedAreaAcres()));
            }
        }
        for (Expense expense : expenseRepository.findByFarmerIdOrderByExpenseDateDesc(farmerId)) {
            int year = expense.getExpenseDate().getYear();
            if (totals.containsKey(year)) totals.get(year)[1] = totals.get(year)[1].add(expense.getAmount());
        }
        for (CropSale sale : cropSaleRepository.findByFarmerIdOrderBySaleDateDesc(farmerId)) {
            int year = sale.getSaleDate().getYear();
            if (totals.containsKey(year)) totals.get(year)[0] = totals.get(year)[0].add(sale.getTotalAmount());
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Integer, BigDecimal[]> entry : totals.entrySet()) {
            BigDecimal revenue = entry.getValue()[0];
            BigDecimal expenses = entry.getValue()[1];
            BigDecimal profit = revenue.subtract(expenses);
            BigDecimal area = areaByYear.get(entry.getKey());
            BigDecimal perAcre = area.compareTo(BigDecimal.ZERO) > 0
                    ? profit.divide(area, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            Map<String, Object> year = new LinkedHashMap<>();
            year.put("year", entry.getKey());
            year.put("totalIncome", revenue);
            year.put("totalExpenses", expenses);
            year.put("netProfit", profit);
            year.put("cultivatedAreaAcres", area);
            year.put("netProfitPerAcre", perAcre);
            result.add(year);
        }
        return result;
    }
}
