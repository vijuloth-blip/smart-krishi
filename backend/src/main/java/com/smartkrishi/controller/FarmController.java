package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.Farm;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.FarmRepository;
import com.smartkrishi.repository.FutureGoalRepository;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/farms")
public class FarmController {

    private final FarmRepository farmRepository;
    private final ActivityLogRepository activityLogRepository;
    private final AuthTokenService authTokenService;
    private final FutureGoalRepository futureGoalRepository;

    public FarmController(FarmRepository farmRepository,
                          ActivityLogRepository activityLogRepository,
                          AuthTokenService authTokenService,
                          FutureGoalRepository futureGoalRepository) {
        this.farmRepository = farmRepository;
        this.activityLogRepository = activityLogRepository;
        this.authTokenService = authTokenService;
        this.futureGoalRepository = futureGoalRepository;
    }

    @GetMapping
    public List<Farm> getMyFarms(@RequestHeader("X-Auth-Token") String token) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        return farmRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId());
    }

    @PostMapping
    public Farm createFarm(@RequestHeader("X-Auth-Token") String token, @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        Farm farm = new Farm();
        farm.setFarmer(farmer);
        farm.setFarmName(String.valueOf(req.getOrDefault("farmName", "")).trim());
        farm.setLocation(String.valueOf(req.getOrDefault("location", "")).trim());
        farm.setDistrict(String.valueOf(req.getOrDefault("district", farmer.getDistrict() != null ? farmer.getDistrict() : "")));
        farm.setState(String.valueOf(req.getOrDefault("state", farmer.getState() != null ? farmer.getState() : "")));
        farm.setTotalAreaAcres(new BigDecimal(String.valueOf(req.get("totalAreaAcres"))));
        farm.setSoilType(String.valueOf(req.getOrDefault("soilType", "Black Soil")));
        farm.setIrrigationType(String.valueOf(req.getOrDefault("irrigationType", "Borewell")));
        farm.setSurveyNumber(String.valueOf(req.getOrDefault("surveyNumber", "")).trim());
        farm.setSoilNitrogen(decimalOrNull(req.get("soilNitrogen")));
        farm.setSoilPhosphorus(decimalOrNull(req.get("soilPhosphorus")));
        farm.setSoilPotassium(decimalOrNull(req.get("soilPotassium")));
        farm.setSoilPh(decimalOrNull(req.get("soilPh")));

        Farm saved = farmRepository.save(farm);
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "ADD_FARM",
                "Added farm: " + saved.getFarmName() + " (" + saved.getTotalAreaAcres() + " acres)"));
        return saved;
    }

    @PutMapping("/{id}")
    public Farm updateFarm(@RequestHeader("X-Auth-Token") String token,
                           @PathVariable Long id,
                           @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        Farm farm = farmRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farm not found."));
        if (!farm.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        farm.setFarmName(String.valueOf(req.getOrDefault("farmName", farm.getFarmName())));
        farm.setLocation(String.valueOf(req.getOrDefault("location", farm.getLocation())));
        farm.setDistrict(String.valueOf(req.getOrDefault("district", farm.getDistrict())));
        farm.setState(String.valueOf(req.getOrDefault("state", farm.getState())));
        if (req.get("totalAreaAcres") != null) {
            farm.setTotalAreaAcres(new BigDecimal(String.valueOf(req.get("totalAreaAcres"))));
        }
        farm.setSoilType(String.valueOf(req.getOrDefault("soilType", farm.getSoilType())));
        farm.setIrrigationType(String.valueOf(req.getOrDefault("irrigationType", farm.getIrrigationType())));
        if (req.containsKey("surveyNumber")) {
            farm.setSurveyNumber(String.valueOf(req.getOrDefault("surveyNumber", "")).trim());
        }
        if (req.containsKey("soilNitrogen")) farm.setSoilNitrogen(decimalOrNull(req.get("soilNitrogen")));
        if (req.containsKey("soilPhosphorus")) farm.setSoilPhosphorus(decimalOrNull(req.get("soilPhosphorus")));
        if (req.containsKey("soilPotassium")) farm.setSoilPotassium(decimalOrNull(req.get("soilPotassium")));
        if (req.containsKey("soilPh")) farm.setSoilPh(decimalOrNull(req.get("soilPh")));
        return farmRepository.save(farm);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public Map<String, String> deleteFarm(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        Farm farm = farmRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Farm not found."));
        if (!farm.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        var goalsToDetach = futureGoalRepository.findByFarmId(id);
        goalsToDetach.forEach(goal -> goal.setFarm(null));
        futureGoalRepository.saveAll(goalsToDetach);
        farmRepository.delete(farm);
        return Map.of("message", "Farm deleted successfully");
    }

    private void requireFarmer(User user) {
        if (!"FARMER".equalsIgnoreCase(user.getRole())) throw new SecurityException("Farmer account required.");
    }

    private BigDecimal decimalOrNull(Object value) {
        if (value == null || String.valueOf(value).trim().isEmpty()) return null;
        return new BigDecimal(String.valueOf(value).trim());
    }
}
