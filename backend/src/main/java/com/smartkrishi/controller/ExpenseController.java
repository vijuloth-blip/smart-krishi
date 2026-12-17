package com.smartkrishi.controller;

import com.smartkrishi.entity.*;
import com.smartkrishi.repository.*;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final CropRecordRepository cropRecordRepository;
    private final ActivityLogRepository activityLogRepository;
    private final AuthTokenService authTokenService;

    public ExpenseController(ExpenseRepository expenseRepository,
                             ExpenseCategoryRepository categoryRepository,
                             CropRecordRepository cropRecordRepository,
                             ActivityLogRepository activityLogRepository,
                             AuthTokenService authTokenService) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.cropRecordRepository = cropRecordRepository;
        this.activityLogRepository = activityLogRepository;
        this.authTokenService = authTokenService;
    }

    @GetMapping("/categories")
    public List<ExpenseCategory> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc();
    }

    @GetMapping
    public List<Expense> getMyExpenses(@RequestHeader("X-Auth-Token") String token,
                                       @RequestParam(required = false) Long cropId) {
        User farmer = authTokenService.requireUser(token);
        if (cropId != null) {
            return expenseRepository.findByCropRecordIdOrderByExpenseDateDesc(cropId);
        }
        return expenseRepository.findByFarmerIdOrderByExpenseDateDesc(farmer.getId());
    }

    @PostMapping
    public Expense createExpense(@RequestHeader("X-Auth-Token") String token, @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        Long cropId = Long.valueOf(String.valueOf(req.get("cropRecordId")));
        Long categoryId = Long.valueOf(String.valueOf(req.get("categoryId")));

        CropRecord crop = cropRecordRepository.findById(cropId)
                .orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
        if (!crop.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        ExpenseCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Expense category not found."));

        Expense expense = new Expense();
        expense.setFarmer(farmer);
        expense.setCropRecord(crop);
        expense.setCategory(category);
        expense.setTitle(String.valueOf(req.get("title")).trim());
        expense.setAmount(new BigDecimal(String.valueOf(req.get("amount"))));
        expense.setExpenseDate(LocalDate.parse(String.valueOf(req.get("expenseDate"))));
        expense.setPaymentMode(String.valueOf(req.getOrDefault("paymentMode", "Cash")));
        expense.setNotes(String.valueOf(req.getOrDefault("notes", "")));

        Expense saved = expenseRepository.save(expense);
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "ADD_EXPENSE",
                "Recorded expense Rs." + saved.getAmount() + " (" + category.getName() + ") for " + crop.getCropName()));
        return saved;
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deleteExpense(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User farmer = authTokenService.requireUser(token);
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Expense record not found."));
        if (!expense.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        expenseRepository.delete(expense);
        return Map.of("message", "Expense deleted successfully");
    }
}
