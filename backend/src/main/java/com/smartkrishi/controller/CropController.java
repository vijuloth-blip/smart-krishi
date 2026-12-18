package com.smartkrishi.controller;

import com.smartkrishi.entity.*;
import com.smartkrishi.repository.*;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/crops")
public class CropController {

    private final CropRecordRepository cropRecordRepository;
    private final CropMasterRepository cropMasterRepository;
    private final FarmRepository farmRepository;
    private final ExpenseRepository expenseRepository;
    private final CropSaleRepository cropSaleRepository;
    private final ActivityLogRepository activityLogRepository;
    private final AuthTokenService authTokenService;

    public CropController(CropRecordRepository cropRecordRepository,
                          CropMasterRepository cropMasterRepository,
                          FarmRepository farmRepository,
                          ExpenseRepository expenseRepository,
                          CropSaleRepository cropSaleRepository,
                          ActivityLogRepository activityLogRepository,
                          AuthTokenService authTokenService) {
        this.cropRecordRepository = cropRecordRepository;
        this.cropMasterRepository = cropMasterRepository;
        this.farmRepository = farmRepository;
        this.expenseRepository = expenseRepository;
        this.cropSaleRepository = cropSaleRepository;
        this.activityLogRepository = activityLogRepository;
        this.authTokenService = authTokenService;
    }

    @GetMapping("/catalog")
    public List<CropMaster> getCropCatalog() {
        return cropMasterRepository.findByActiveTrueOrderByCropNameAsc();
    }

    @GetMapping
    public List<Map<String, Object>> getMyCrops(@RequestHeader("X-Auth-Token") String token) {
        User farmer = authTokenService.requireUser(token);
        List<CropRecord> records = cropRecordRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId());
        List<Map<String, Object>> result = new ArrayList<>();
        for (CropRecord c : records) {
            BigDecimal totalExpense = expenseRepository.sumAmountByCropRecordId(c.getId());
            BigDecimal totalIncome = cropSaleRepository.sumTotalAmountByCropRecordId(c.getId());
            BigDecimal profitLoss = totalIncome.subtract(totalExpense);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("farmId", c.getFarm().getId());
            item.put("farmName", c.getFarm().getFarmName());
            item.put("cropName", c.getCropName());
            item.put("variety", c.getVariety());
            item.put("season", c.getSeason());
            item.put("sowingDate", c.getSowingDate());
            item.put("expectedHarvestDate", c.getExpectedHarvestDate());
            item.put("cultivatedAreaAcres", c.getCultivatedAreaAcres());
            item.put("status", c.getStatus());
            item.put("historicalEntry", c.getHistoricalEntry());
            item.put("lockedAt", c.getLockedAt());
            item.put("growthStage", c.getGrowthStage());
            item.put("notes", c.getNotes());
            item.put("totalExpense", totalExpense);
            item.put("totalIncome", totalIncome);
            item.put("profitLoss", profitLoss);
            result.add(item);
        }
        return result;
    }

    @PostMapping
    public CropRecord createCrop(@RequestHeader("X-Auth-Token") String token, @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        Long farmId = Long.valueOf(String.valueOf(req.get("farmId")));
        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new IllegalArgumentException("Selected farm not found."));
        if (!farm.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied to selected farm.");
        }

        CropRecord crop = new CropRecord();
        crop.setFarmer(farmer);
        crop.setFarm(farm);
        crop.setCropName(String.valueOf(req.get("cropName")).trim());
        crop.setVariety(String.valueOf(req.getOrDefault("variety", "")));
        crop.setSeason(String.valueOf(req.getOrDefault("season", "Kharif")));
        crop.setSowingDate(LocalDate.parse(String.valueOf(req.get("sowingDate"))));
        if (req.get("expectedHarvestDate") != null && !String.valueOf(req.get("expectedHarvestDate")).isBlank()) {
            crop.setExpectedHarvestDate(LocalDate.parse(String.valueOf(req.get("expectedHarvestDate"))));
        }
        crop.setCultivatedAreaAcres(new BigDecimal(String.valueOf(req.get("cultivatedAreaAcres"))));
        crop.setStatus(validateStatus(String.valueOf(req.getOrDefault("status", "GROWING"))));
        crop.setHistoricalEntry(crop.getSowingDate().isBefore(LocalDate.now()));
        if ("ARCHIVED".equals(crop.getStatus())) crop.setLockedAt(LocalDateTime.now());
        crop.setGrowthStage(String.valueOf(req.getOrDefault("growthStage", "")));
        crop.setNotes(String.valueOf(req.getOrDefault("notes", "")));

        CropRecord saved = cropRecordRepository.save(crop);
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "ADD_CROP",
                "Added crop record: " + saved.getCropName() + " on " + farm.getFarmName()));
        return saved;
    }

    @PutMapping("/{id}")
    public CropRecord updateCrop(@RequestHeader("X-Auth-Token") String token,
                                 @PathVariable Long id,
                                 @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        CropRecord crop = cropRecordRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
        if (!crop.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        if (crop.getLockedAt() != null || "ARCHIVED".equalsIgnoreCase(crop.getStatus()))
            throw new IllegalArgumentException("This archived record is locked. Submit a past-record correction request for staff review.");
        if (req.get("farmId") != null) {
            Long farmId = Long.valueOf(String.valueOf(req.get("farmId")));
            Farm farm = farmRepository.findById(farmId)
                    .orElseThrow(() -> new IllegalArgumentException("Farm not found."));
            crop.setFarm(farm);
        }
        crop.setCropName(String.valueOf(req.getOrDefault("cropName", crop.getCropName())));
        crop.setVariety(String.valueOf(req.getOrDefault("variety", crop.getVariety())));
        crop.setSeason(String.valueOf(req.getOrDefault("season", crop.getSeason())));
        if (req.get("sowingDate") != null) {
            crop.setSowingDate(LocalDate.parse(String.valueOf(req.get("sowingDate"))));
        }
        if (req.get("expectedHarvestDate") != null && !String.valueOf(req.get("expectedHarvestDate")).isBlank()) {
            crop.setExpectedHarvestDate(LocalDate.parse(String.valueOf(req.get("expectedHarvestDate"))));
        }
        if (req.get("cultivatedAreaAcres") != null) {
            crop.setCultivatedAreaAcres(new BigDecimal(String.valueOf(req.get("cultivatedAreaAcres"))));
        }
        String nextStatus=validateStatus(String.valueOf(req.getOrDefault("status", crop.getStatus())));
        if(!canAdvance(crop.getStatus(),nextStatus))throw new IllegalArgumentException("Crop status follows the lifecycle: Planned → Sown/Active → Growing → Harvested → Sold/Settled → Archived.");
        crop.setStatus(nextStatus);
        if (req.get("sowingDate") != null) crop.setHistoricalEntry(crop.getSowingDate().isBefore(LocalDate.now()));
        if ("ARCHIVED".equals(nextStatus)) crop.setLockedAt(LocalDateTime.now());
        crop.setGrowthStage(String.valueOf(req.getOrDefault("growthStage", crop.getGrowthStage() == null ? "" : crop.getGrowthStage())));
        crop.setNotes(String.valueOf(req.getOrDefault("notes", crop.getNotes())));
        return cropRecordRepository.save(crop);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deleteCrop(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User farmer = authTokenService.requireUser(token);
        CropRecord crop = cropRecordRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
        if (!crop.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        if (crop.getLockedAt() != null || "ARCHIVED".equalsIgnoreCase(crop.getStatus()))
            throw new IllegalArgumentException("Archived records are locked and cannot be deleted. Submit a past-record correction request if needed.");
        cropRecordRepository.delete(crop);
        return Map.of("message", "Crop record deleted successfully");
    }

    private String validateStatus(String status) {
        String value=status==null?"":status.trim().toUpperCase(Locale.ROOT);
        if(!Set.of("PLANNED","SOWN_ACTIVE","GROWING","HARVESTED","SOLD_SETTLED","ARCHIVED","SOLD").contains(value))
            throw new IllegalArgumentException("Choose a valid crop lifecycle status.");
        return "SOLD".equals(value)?"SOLD_SETTLED":value;
    }

    private boolean canAdvance(String current,String next){
        String value=current==null?"GROWING":current.toUpperCase(Locale.ROOT);if("SOLD".equals(value))value="SOLD_SETTLED";if(value.equals(next))return true;
        return switch(value){case "PLANNED"->"SOWN_ACTIVE".equals(next);case "SOWN_ACTIVE"->"GROWING".equals(next);case "GROWING"->"HARVESTED".equals(next);case "HARVESTED"->"SOLD_SETTLED".equals(next);case "SOLD_SETTLED"->"ARCHIVED".equals(next);default->false;};
    }
}
