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
        requireFarmer(farmer);
        if (cropId != null) {
            CropRecord crop = cropRecordRepository.findById(cropId).orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
            if (!crop.getFarmer().getId().equals(farmer.getId())) throw new SecurityException("Access denied.");
            return expenseRepository.findByCropRecordIdOrderByExpenseDateDesc(cropId);
        }
        return expenseRepository.findByFarmerIdOrderByExpenseDateDesc(farmer.getId());
    }

    @PostMapping
    public Expense createExpense(@RequestHeader("X-Auth-Token") String token, @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        Long cropId = Long.valueOf(String.valueOf(req.get("cropRecordId")));
        Long categoryId = Long.valueOf(String.valueOf(req.get("categoryId")));

        CropRecord crop = cropRecordRepository.findById(cropId)
                .orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
        if (!crop.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        ExpenseCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Expense category not found."));
        if (!Boolean.TRUE.equals(category.getActive())) throw new IllegalArgumentException("Choose an active expense category.");

        Expense expense = new Expense();
        expense.setFarmer(farmer);
        expense.setCropRecord(crop);
        expense.setCategory(category);
        expense.setTitle(String.valueOf(req.get("title")).trim());
        expense.setAmount(new BigDecimal(String.valueOf(req.get("amount"))));
        expense.setExpenseDate(LocalDate.parse(String.valueOf(req.get("expenseDate"))));
        expense.setPaymentMode(String.valueOf(req.getOrDefault("paymentMode", "Cash")));
        expense.setNotes(String.valueOf(req.getOrDefault("notes", "")));
        validateExpense(expense);

        Expense saved = expenseRepository.save(expense);
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "ADD_EXPENSE",
                "Recorded expense Rs." + saved.getAmount() + " (" + category.getName() + ") for " + crop.getCropName()));
        return saved;
    }

    @PutMapping("/{id}")
    public Expense updateExpense(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id,
                                 @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        Expense expense = expenseRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Expense record not found."));
        if (!expense.getFarmer().getId().equals(farmer.getId())) throw new SecurityException("Access denied.");
        if (req.get("cropRecordId") != null) {
            CropRecord crop = cropRecordRepository.findById(Long.valueOf(String.valueOf(req.get("cropRecordId"))))
                    .orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
            if (!crop.getFarmer().getId().equals(farmer.getId())) throw new SecurityException("Access denied to selected crop.");
            expense.setCropRecord(crop);
        }
        if (req.get("categoryId") != null) {
            ExpenseCategory category = categoryRepository.findById(Long.valueOf(String.valueOf(req.get("categoryId"))))
                    .orElseThrow(() -> new IllegalArgumentException("Expense category not found."));
            if (!Boolean.TRUE.equals(category.getActive())) throw new IllegalArgumentException("Choose an active expense category.");
            expense.setCategory(category);
        }
        if (req.get("title") != null) expense.setTitle(String.valueOf(req.get("title")).trim());
        if (req.get("amount") != null) expense.setAmount(new BigDecimal(String.valueOf(req.get("amount"))));
        if (req.get("expenseDate") != null) expense.setExpenseDate(LocalDate.parse(String.valueOf(req.get("expenseDate"))));
        if (req.containsKey("paymentMode")) expense.setPaymentMode(String.valueOf(req.getOrDefault("paymentMode", "")));
        if (req.containsKey("notes")) expense.setNotes(String.valueOf(req.getOrDefault("notes", "")));
        validateExpense(expense);
        Expense saved = expenseRepository.save(expense);
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "EDIT_EXPENSE", "Updated expense record #" + id));
        return saved;
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deleteExpense(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Expense record not found."));
        if (!expense.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "DELETE_EXPENSE", "Deleted expense record #" + id + " (₹" + expense.getAmount() + ")"));
        expenseRepository.delete(expense);
        return Map.of("message", "Expense deleted successfully");
    }

    private void validateExpense(Expense expense) {
        if (expense.getTitle() == null || expense.getTitle().isBlank()) throw new IllegalArgumentException("Enter an expense title.");
        if (expense.getTitle().length() > 150) throw new IllegalArgumentException("Expense title is too long.");
        if (expense.getAmount() == null || expense.getAmount().signum() <= 0) throw new IllegalArgumentException("Expense amount must be greater than zero.");
        if (expense.getExpenseDate() == null || expense.getExpenseDate().isAfter(LocalDate.now())) throw new IllegalArgumentException("Choose a valid expense date that is not in the future.");
    }

    private void requireFarmer(User user) {
        if (!"FARMER".equalsIgnoreCase(user.getRole())) throw new SecurityException("Farmer account required.");
    }
}
