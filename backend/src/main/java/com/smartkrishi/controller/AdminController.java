package com.smartkrishi.controller;

import com.smartkrishi.entity.*;
import com.smartkrishi.repository.*;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final FarmRepository farmRepository;
    private final CropRecordRepository cropRecordRepository;
    private final CropMasterRepository cropMasterRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final ExpenseRepository expenseRepository;
    private final CropSaleRepository cropSaleRepository;
    private final ActivityLogRepository activityLogRepository;
    private final AuthTokenService authTokenService;
    private final BCryptPasswordEncoder passwordEncoder;

    public AdminController(UserRepository userRepository,
                           FarmRepository farmRepository,
                           CropRecordRepository cropRecordRepository,
                           CropMasterRepository cropMasterRepository,
                           ExpenseCategoryRepository categoryRepository,
                           ExpenseRepository expenseRepository,
                           CropSaleRepository cropSaleRepository,
                           ActivityLogRepository activityLogRepository,
                           AuthTokenService authTokenService,
                           BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.farmRepository = farmRepository;
        this.cropRecordRepository = cropRecordRepository;
        this.cropMasterRepository = cropMasterRepository;
        this.categoryRepository = categoryRepository;
        this.expenseRepository = expenseRepository;
        this.cropSaleRepository = cropSaleRepository;
        this.activityLogRepository = activityLogRepository;
        this.authTokenService = authTokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> getAdminDashboard(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireAdmin(token);
        BigDecimal totalExpenses = expenseRepository.sumAllExpenses();
        BigDecimal totalSales = cropSaleRepository.sumAllSales();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalFarmers", userRepository.countNonDeletedByRole("FARMER"));
        res.put("deletedFarmers", userRepository.countDeletedByRole("FARMER"));
        res.put("totalFarms", farmRepository.count());
        res.put("totalCrops", cropRecordRepository.count());
        res.put("totalExpenseCategories", categoryRepository.count());
        res.put("totalCatalogCrops", cropMasterRepository.count());
        res.put("totalSystemExpenses", totalExpenses);
        res.put("totalSystemSales", totalSales);
        res.put("netSystemProfit", totalSales.subtract(totalExpenses));
        res.put("recentActivities", activityLogRepository.findTop50ByOrderByCreatedAtDesc());
        return res;
    }

    @GetMapping("/farmers")
    public List<User> getAllFarmers(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireAdmin(token);
        return userRepository.findNonDeletedByRole("FARMER");
    }

    @GetMapping("/farmers/deleted")
    public List<User> getDeletedFarmers(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireAdmin(token);
        return userRepository.findDeletedByRole("FARMER");
    }

    @PutMapping("/farmers/{id}")
    public User updateFarmer(@RequestHeader("X-Auth-Token") String token,
                             @PathVariable Long id,
                             @RequestBody Map<String, Object> req) {
        User admin = authTokenService.requireAdmin(token);
        User farmer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farmer account not found."));
        if (!"FARMER".equalsIgnoreCase(farmer.getRole())) {
            throw new IllegalArgumentException("Only farmer accounts can be edited here.");
        }

        String fullName = String.valueOf(req.getOrDefault("fullName", farmer.getFullName())).trim();
        String email = String.valueOf(req.getOrDefault("email", farmer.getEmail())).trim();
        String phone = String.valueOf(req.getOrDefault("phone", farmer.getPhone())).trim();

        if (fullName.isEmpty() || email.isEmpty() || phone.isEmpty()) {
            throw new IllegalArgumentException("Name, Gmail ID, and Phone number are required.");
        }
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new IllegalArgumentException("Another user already has this Gmail ID.");
        }

        farmer.setFullName(fullName);
        farmer.setEmail(email);
        farmer.setPhone(phone);
        if (req.containsKey("village")) {
            farmer.setVillage(String.valueOf(req.getOrDefault("village", "")).trim());
        }
        if (req.containsKey("district")) {
            farmer.setDistrict(String.valueOf(req.getOrDefault("district", "")).trim());
        }
        if (req.containsKey("state")) {
            farmer.setState(String.valueOf(req.getOrDefault("state", "")).trim());
        }

        boolean passwordUpdated = false;
        if (req.get("password") != null) {
            String newPassword = String.valueOf(req.get("password")).trim();
            if (!newPassword.isEmpty()) {
                if (newPassword.length() < 6) {
                    throw new IllegalArgumentException("New password must be at least 6 characters.");
                }
                farmer.setPasswordHash(passwordEncoder.encode(newPassword));
                passwordUpdated = true;
            }
        }

        User saved = userRepository.save(farmer);
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "EDIT_FARMER",
                "Updated farmer details for " + saved.getFullName() + " (" + saved.getEmail() + ")"
                        + (passwordUpdated ? " including password reset" : "")));
        return saved;
    }

    @PatchMapping("/farmers/{id}/toggle-status")
    public User toggleFarmerStatus(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User admin = authTokenService.requireAdmin(token);
        User farmer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farmer not found."));
        if (Boolean.TRUE.equals(farmer.getDeleted())) {
            throw new IllegalArgumentException("Account is temporarily deleted. Restore it first.");
        }
        farmer.setActive(!Boolean.TRUE.equals(farmer.getActive()));
        User saved = userRepository.save(farmer);
        if (!Boolean.TRUE.equals(saved.getActive())) {
            authTokenService.invalidateUserTokens(saved.getId());
        }
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "USER_STATUS",
                (saved.getActive() ? "Activated" : "Deactivated") + " farmer account: " + saved.getFullName()));
        return saved;
    }

    @PatchMapping("/farmers/{id}/soft-delete")
    public User softDeleteFarmer(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User admin = authTokenService.requireAdmin(token);
        User farmer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farmer not found."));
        if (!"FARMER".equalsIgnoreCase(farmer.getRole())) {
            throw new IllegalArgumentException("Cannot delete admin account.");
        }
        farmer.setDeleted(true);
        farmer.setActive(false);
        farmer.setDeletedAt(LocalDateTime.now());
        User saved = userRepository.save(farmer);
        authTokenService.invalidateUserTokens(saved.getId());
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "TEMP_DELETE_FARMER",
                "Temporarily deleted farmer account: " + saved.getFullName() + " (" + saved.getEmail() + ")"));
        return saved;
    }

    @PatchMapping("/farmers/{id}/restore")
    public User restoreFarmer(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User admin = authTokenService.requireAdmin(token);
        User farmer = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farmer not found."));
        farmer.setDeleted(false);
        farmer.setActive(true);
        farmer.setDeletedAt(null);
        User saved = userRepository.save(farmer);
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "RESTORE_FARMER",
                "Restored farmer account: " + saved.getFullName() + " (" + saved.getEmail() + ")"));
        return saved;
    }

    @GetMapping("/categories")
    public List<ExpenseCategory> getAllCategories(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireAdmin(token);
        return categoryRepository.findAll();
    }

    @PostMapping("/categories")
    public ExpenseCategory createCategory(@RequestHeader("X-Auth-Token") String token,
                                          @RequestBody ExpenseCategory req) {
        User admin = authTokenService.requireAdmin(token);
        if (categoryRepository.existsByNameIgnoreCase(req.getName().trim())) {
            throw new IllegalArgumentException("Category already exists.");
        }
        req.setName(req.getName().trim());
        req.setActive(true);
        ExpenseCategory saved = categoryRepository.save(req);
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "ADD_CATEGORY",
                "Created expense category: " + saved.getName()));
        return saved;
    }

    @PatchMapping("/categories/{id}/toggle")
    public ExpenseCategory toggleCategory(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        authTokenService.requireAdmin(token);
        ExpenseCategory cat = categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Category not found."));
        cat.setActive(!Boolean.TRUE.equals(cat.getActive()));
        return categoryRepository.save(cat);
    }

    @GetMapping("/crop-catalog")
    public List<CropMaster> getAllCatalogCrops(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireAdmin(token);
        return cropMasterRepository.findAll();
    }

    @PostMapping("/crop-catalog")
    public CropMaster createCatalogCrop(@RequestHeader("X-Auth-Token") String token,
                                        @RequestBody CropMaster req) {
        User admin = authTokenService.requireAdmin(token);
        if (cropMasterRepository.existsByCropNameIgnoreCase(req.getCropName().trim())) {
            throw new IllegalArgumentException("Crop already exists in catalog.");
        }
        req.setCropName(req.getCropName().trim());
        req.setActive(true);
        CropMaster saved = cropMasterRepository.save(req);
        activityLogRepository.save(new ActivityLog(admin.getFullName(), "ADMIN", "ADD_CATALOG_CROP",
                "Added crop to catalog: " + saved.getCropName()));
        return saved;
    }

    @PatchMapping("/crop-catalog/{id}/toggle")
    public CropMaster toggleCatalogCrop(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        authTokenService.requireAdmin(token);
        CropMaster crop = cropMasterRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Crop not found in catalog."));
        crop.setActive(!Boolean.TRUE.equals(crop.getActive()));
        return cropMasterRepository.save(crop);
    }

    @DeleteMapping("/crop-catalog/{id}")
    public Map<String, String> deleteCatalogCrop(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        authTokenService.requireAdmin(token);
        cropMasterRepository.deleteById(id);
        return Map.of("message", "Crop removed from catalog");
    }

    @GetMapping("/activities")
    public List<ActivityLog> getActivities(@RequestHeader("X-Auth-Token") String token) {
        authTokenService.requireAdmin(token);
        return activityLogRepository.findTop50ByOrderByCreatedAtDesc();
    }
}
