package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.ColdStorageBooking;
import com.smartkrishi.entity.Farm;
import com.smartkrishi.entity.FutureGoal;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.ColdStorageBookingRepository;
import com.smartkrishi.repository.FarmRepository;
import com.smartkrishi.repository.FutureGoalRepository;
import com.smartkrishi.service.AuthTokenService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/farmer/future-plans")
public class FuturePlannerController {
    private final FutureGoalRepository goals;
    private final ColdStorageBookingRepository bookings;
    private final FarmRepository farms;
    private final ActivityLogRepository logs;
    private final AuthTokenService tokens;

    public FuturePlannerController(FutureGoalRepository goals, ColdStorageBookingRepository bookings,
                                   FarmRepository farms, ActivityLogRepository logs, AuthTokenService tokens) {
        this.goals = goals;
        this.bookings = bookings;
        this.farms = farms;
        this.logs = logs;
        this.tokens = tokens;
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestHeader("X-Auth-Token") String token) {
        User farmer = requireFarmer(token);
        return goals.findByFarmerIdOrderByTargetYearAscCreatedAtDesc(farmer.getId()).stream()
                .map(goal -> goalView(goal, bookings.findByGoalIdOrderByCreatedAtDesc(goal.getId())))
                .toList();
    }

    @PostMapping
    @Transactional
    public Map<String, Object> create(@RequestHeader("X-Auth-Token") String token,
                                      @RequestBody Map<String, Object> body) {
        User farmer = requireFarmer(token);
        FutureGoal goal = new FutureGoal();
        goal.setFarmer(farmer);
        assign(goal, farmer, body, false);
        FutureGoal saved = goals.save(goal);
        log(farmer, "FUTURE_PLAN_CREATED", "Planned " + saved.getCropName() + " for " + saved.getTargetSeason() + " " + saved.getTargetYear());
        return goalView(saved, List.of());
    }

    @PutMapping("/{id}")
    @Transactional
    public Map<String, Object> update(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id,
                                      @RequestBody Map<String, Object> body) {
        User farmer = requireFarmer(token);
        FutureGoal goal = ownGoal(farmer, id);
        if (!"PLANNED".equals(goal.getStatus())) throw new IllegalArgumentException("Only a planned goal can be edited.");
        assign(goal, farmer, body, true);
        goal.setUpdatedAt(LocalDateTime.now());
        FutureGoal saved = goals.save(goal);
        log(farmer, "FUTURE_PLAN_UPDATED", "Updated plan #" + id + " for " + saved.getCropName());
        return goalView(saved, bookings.findByGoalIdOrderByCreatedAtDesc(id));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public Map<String, String> withdraw(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User farmer = requireFarmer(token);
        FutureGoal goal = ownGoal(farmer, id);
        if (!"PLANNED".equals(goal.getStatus())) throw new IllegalArgumentException("Only a planned goal can be withdrawn.");
        goal.setStatus("WITHDRAWN");
        goal.setUpdatedAt(LocalDateTime.now());
        goals.save(goal);
        log(farmer, "FUTURE_PLAN_WITHDRAWN", "Withdrew plan #" + id + " for " + goal.getCropName());
        return Map.of("message", "Plan withdrawn.");
    }

    @PostMapping("/{id}/storage-requests")
    @Transactional
    public Map<String, Object> requestStorage(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id,
                                               @RequestBody Map<String, Object> body) {
        User farmer = requireFarmer(token);
        FutureGoal goal = ownGoal(farmer, id);
        if (!"PLANNED".equals(goal.getStatus())) throw new IllegalArgumentException("Storage can only be requested for an active future plan.");
        String facility = text(body, "facilityName", 150);
        BigDecimal quantity = decimal(body, "quantityQtl", true);
        LocalDate start = date(body, "storageStart");
        LocalDate end = date(body, "storageEnd");
        if (facility.isBlank()) throw new IllegalArgumentException("Enter the cold-storage facility name.");
        if (quantity.signum() <= 0) throw new IllegalArgumentException("Storage quantity must be greater than zero.");
        if (start.isBefore(LocalDate.now()) || !end.isAfter(start)) throw new IllegalArgumentException("Choose a future start date and an end date after it.");
        ColdStorageBooking booking = new ColdStorageBooking();
        booking.setGoal(goal);
        booking.setFarmer(farmer);
        booking.setFacilityName(facility);
        booking.setQuantityQtl(quantity);
        booking.setStorageStart(start);
        booking.setStorageEnd(end);
        booking.setStatus("REQUESTED");
        ColdStorageBooking saved = bookings.save(booking);
        log(farmer, "COLD_STORAGE_REQUESTED", "Requested " + quantity + " quintals at " + facility);
        return bookingView(saved);
    }

    private User requireFarmer(String token) {
        User user = tokens.requireUser(token);
        if (!"FARMER".equalsIgnoreCase(user.getRole())) throw new SecurityException("Farmer account required.");
        return user;
    }

    private FutureGoal ownGoal(User farmer, Long id) {
        FutureGoal goal = goals.findById(id).orElseThrow(() -> new IllegalArgumentException("Future plan not found."));
        if (!goal.getFarmer().getId().equals(farmer.getId())) throw new SecurityException("This plan belongs to another farmer.");
        return goal;
    }

    private void assign(FutureGoal goal, User farmer, Map<String, Object> body, boolean partial) {
        String crop = text(body, "cropName", 100);
        String category = text(body, "cropCategory", 40);
        String season = text(body, "targetSeason", 24).toUpperCase(Locale.ROOT);
        Integer year = integer(body, "targetYear");
        if (partial && crop.isBlank()) crop = goal.getCropName();
        if (partial && category.isBlank()) category = goal.getCropCategory();
        if (partial && season.isBlank()) season = goal.getTargetSeason();
        if (year == null && partial) year = goal.getTargetYear();
        if (crop.isBlank() || category.isBlank()) throw new IllegalArgumentException("Enter the crop and category.");
        if (!Set.of("KHARIF", "RABI", "ZAID", "YEAR_ROUND").contains(season)) throw new IllegalArgumentException("Choose Kharif, Rabi, Zaid, or year-round.");
        if (year == null || year < LocalDate.now().getYear() || year > LocalDate.now().getYear() + 10) throw new IllegalArgumentException("Choose a target year within the next ten years.");
        goal.setCropName(crop);
        goal.setCropCategory(category);
        goal.setTargetSeason(season);
        goal.setTargetYear(year);
        goal.setSeedBudgetInr(optionalDecimal(body, "seedBudgetInr", goal.getSeedBudgetInr(), partial));
        goal.setFertilizerBudgetInr(optionalDecimal(body, "fertilizerBudgetInr", goal.getFertilizerBudgetInr(), partial));
        goal.setLaborBudgetInr(optionalDecimal(body, "laborBudgetInr", goal.getLaborBudgetInr(), partial));
        goal.setIrrigationBudgetInr(optionalDecimal(body, "irrigationBudgetInr", goal.getIrrigationBudgetInr(), partial));
        goal.setProjectedYieldQtl(optionalDecimal(body, "projectedYieldQtl", goal.getProjectedYieldQtl(), partial));
        goal.setEstimatedNetProfitInr(optionalDecimal(body, "estimatedNetProfitInr", goal.getEstimatedNetProfitInr(), partial));
        if (!partial || body.containsKey("notes")) goal.setNotes(text(body, "notes", 2000));
        if (!partial || body.containsKey("farmId")) {
            Object farmId = body.get("farmId");
            if (farmId == null || String.valueOf(farmId).isBlank()) goal.setFarm(null);
            else {
                Farm farm = farms.findById(Long.valueOf(String.valueOf(farmId))).orElseThrow(() -> new IllegalArgumentException("Farm not found."));
                if (!farm.getFarmer().getId().equals(farmer.getId())) throw new SecurityException("That farm does not belong to you.");
                goal.setFarm(farm);
            }
        }
    }

    private BigDecimal optionalDecimal(Map<String, Object> body, String key, BigDecimal previous, boolean partial) {
        Object value = body.get(key);
        if (value == null || String.valueOf(value).isBlank()) return partial ? previous : BigDecimal.ZERO;
        BigDecimal result;
        try { result = new BigDecimal(String.valueOf(value)); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Enter a valid number for " + key + "."); }
        if ("estimatedNetProfitInr".equals(key)) return result;
        if (result.signum() < 0) throw new IllegalArgumentException("Budgets and projected yield cannot be negative.");
        return result;
    }

    private BigDecimal decimal(Map<String, Object> body, String key, boolean required) {
        Object value = body.get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            if (required) throw new IllegalArgumentException("Enter " + key + ".");
            return BigDecimal.ZERO;
        }
        try { return new BigDecimal(String.valueOf(value)); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Enter a valid number for " + key + "."); }
    }

    private Integer integer(Map<String, Object> body, String key) {
        try { return body.get(key) == null ? null : Integer.valueOf(String.valueOf(body.get(key))); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Enter a valid target year."); }
    }

    private LocalDate date(Map<String, Object> body, String key) {
        try { return LocalDate.parse(text(body, key, 20)); }
        catch (RuntimeException ex) { throw new IllegalArgumentException("Choose a valid " + key + " date."); }
    }

    private String text(Map<String, Object> body, String key, int max) {
        Object value = body.get(key);
        String result = value == null ? "" : String.valueOf(value).trim();
        return result.substring(0, Math.min(result.length(), max));
    }

    private Map<String, Object> goalView(FutureGoal goal, List<ColdStorageBooking> storage) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", goal.getId()); view.put("cropName", goal.getCropName()); view.put("cropCategory", goal.getCropCategory());
        view.put("targetSeason", goal.getTargetSeason()); view.put("targetYear", goal.getTargetYear());
        view.put("farmId", goal.getFarm() == null ? null : goal.getFarm().getId());
        view.put("farmName", goal.getFarm() == null ? "" : goal.getFarm().getFarmName());
        view.put("seedBudgetInr", goal.getSeedBudgetInr()); view.put("fertilizerBudgetInr", goal.getFertilizerBudgetInr());
        view.put("laborBudgetInr", goal.getLaborBudgetInr()); view.put("irrigationBudgetInr", goal.getIrrigationBudgetInr());
        view.put("projectedYieldQtl", goal.getProjectedYieldQtl()); view.put("estimatedNetProfitInr", goal.getEstimatedNetProfitInr());
        view.put("status", goal.getStatus()); view.put("notes", goal.getNotes()); view.put("createdAt", goal.getCreatedAt());
        view.put("updatedAt", goal.getUpdatedAt()); view.put("storageRequests", storage.stream().map(this::bookingView).toList());
        return view;
    }

    private Map<String, Object> bookingView(ColdStorageBooking booking) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", booking.getId()); view.put("goalId", booking.getGoal().getId()); view.put("facilityName", booking.getFacilityName());
        view.put("quantityQtl", booking.getQuantityQtl()); view.put("storageStart", booking.getStorageStart());
        view.put("storageEnd", booking.getStorageEnd()); view.put("status", booking.getStatus());
        view.put("response", booking.getResponse()); view.put("createdAt", booking.getCreatedAt());
        return view;
    }

    private void log(User farmer, String action, String description) {
        logs.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), action, description));
    }
}
