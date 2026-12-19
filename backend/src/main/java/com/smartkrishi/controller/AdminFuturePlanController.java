package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.ColdStorageBooking;
import com.smartkrishi.entity.FutureGoal;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.ColdStorageBookingRepository;
import com.smartkrishi.repository.FutureGoalRepository;
import com.smartkrishi.service.AuthTokenService;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/future-plans")
public class AdminFuturePlanController {
    private final FutureGoalRepository goals;
    private final ColdStorageBookingRepository bookings;
    private final ActivityLogRepository logs;
    private final AuthTokenService tokens;

    public AdminFuturePlanController(FutureGoalRepository goals, ColdStorageBookingRepository bookings,
                                     ActivityLogRepository logs, AuthTokenService tokens) {
        this.goals = goals; this.bookings = bookings; this.logs = logs; this.tokens = tokens;
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestHeader("X-Auth-Token") String token) {
        User staff = tokens.requireAdmin(token);
        return goals.findAllByOrderByTargetYearAscCreatedAtDesc().stream().filter(goal -> inScope(staff, goal.getFarmer()))
                .map(goal -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", goal.getId()); row.put("cropName", goal.getCropName()); row.put("cropCategory", goal.getCropCategory());
                    row.put("targetSeason", goal.getTargetSeason()); row.put("targetYear", goal.getTargetYear());
                    row.put("projectedYieldQtl", goal.getProjectedYieldQtl()); row.put("estimatedNetProfitInr", goal.getEstimatedNetProfitInr());
                    row.put("totalBudgetInr", goal.getSeedBudgetInr().add(goal.getFertilizerBudgetInr()).add(goal.getLaborBudgetInr()).add(goal.getIrrigationBudgetInr()));
                    row.put("status", goal.getStatus()); row.put("notes", goal.getNotes());
                    row.put("farmerName", goal.getFarmer().getFullName()); row.put("farmerEmail", goal.getFarmer().getEmail());
                    row.put("district", goal.getFarmer().getDistrict()); row.put("state", goal.getFarmer().getState());
                    row.put("farmName", goal.getFarm() == null ? "" : goal.getFarm().getFarmName());
                    row.put("storageRequests", bookings.findByGoalIdOrderByCreatedAtDesc(goal.getId()).stream().map(this::bookingView).toList());
                    return row;
                }).toList();
    }

    @GetMapping("/storage-requests")
    public List<Map<String, Object>> storageRequests(@RequestHeader("X-Auth-Token") String token) {
        User staff = tokens.requireAdmin(token);
        return bookings.findAllByOrderByCreatedAtDesc().stream().filter(booking -> inScope(staff, booking.getFarmer()))
                .map(this::bookingView).toList();
    }

    @PatchMapping("/storage-requests/{id}")
    @Transactional
    public Map<String, Object> reviewStorage(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id,
                                            @RequestBody Map<String, String> body) {
        User staff = tokens.requireAdmin(token);
        ColdStorageBooking booking = bookings.findById(id).orElseThrow(() -> new IllegalArgumentException("Storage request not found."));
        if (!inScope(staff, booking.getFarmer())) throw new SecurityException("This request is outside your district scope.");
        String status = body.getOrDefault("status", "").trim().toUpperCase(Locale.ROOT);
        if (!Set.of("IN_REVIEW", "APPROVED", "REJECTED", "CANCELLED", "COMPLETED").contains(status)) throw new IllegalArgumentException("Choose a valid storage request status.");
        booking.setStatus(status);
        String response = body.getOrDefault("response", "").trim();
        booking.setResponse(response.substring(0, Math.min(response.length(), 1200)));
        ColdStorageBooking saved = bookings.save(booking);
        logs.save(new ActivityLog(staff.getFullName(), staff.getRole(), "COLD_STORAGE_REVIEW",
                status + " storage request #" + id + " for " + booking.getFarmer().getFullName()));
        return bookingView(saved);
    }

    private boolean inScope(User staff, User farmer) {
        return "ADMIN".equalsIgnoreCase(staff.getRole())
                || (staff.getDistrict() != null && staff.getState() != null
                && staff.getDistrict().equalsIgnoreCase(farmer.getDistrict())
                && staff.getState().equalsIgnoreCase(farmer.getState()));
    }

    private Map<String, Object> bookingView(ColdStorageBooking booking) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", booking.getId()); row.put("goalId", booking.getGoal().getId());
        row.put("cropName", booking.getGoal().getCropName()); row.put("targetSeason", booking.getGoal().getTargetSeason());
        row.put("targetYear", booking.getGoal().getTargetYear()); row.put("facilityName", booking.getFacilityName());
        row.put("quantityQtl", booking.getQuantityQtl()); row.put("storageStart", booking.getStorageStart());
        row.put("storageEnd", booking.getStorageEnd()); row.put("status", booking.getStatus());
        row.put("response", booking.getResponse()); row.put("farmerName", booking.getFarmer().getFullName());
        row.put("farmerEmail", booking.getFarmer().getEmail()); row.put("district", booking.getFarmer().getDistrict());
        row.put("state", booking.getFarmer().getState()); row.put("createdAt", booking.getCreatedAt());
        return row;
    }
}
