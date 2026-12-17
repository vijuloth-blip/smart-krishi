package com.smartkrishi.controller;

import com.smartkrishi.entity.CropRecord;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.*;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
            row.put("farmName", c.getFarm().getFarmName());
            row.put("season", c.getSeason());
            row.put("areaAcres", c.getCultivatedAreaAcres());
            row.put("status", c.getStatus());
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
        return response;
    }
}
