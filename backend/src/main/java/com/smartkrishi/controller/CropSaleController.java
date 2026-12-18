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
@RequestMapping("/api/sales")
public class CropSaleController {

    private final CropSaleRepository cropSaleRepository;
    private final CropRecordRepository cropRecordRepository;
    private final ActivityLogRepository activityLogRepository;
    private final AuthTokenService authTokenService;

    public CropSaleController(CropSaleRepository cropSaleRepository,
                              CropRecordRepository cropRecordRepository,
                              ActivityLogRepository activityLogRepository,
                              AuthTokenService authTokenService) {
        this.cropSaleRepository = cropSaleRepository;
        this.cropRecordRepository = cropRecordRepository;
        this.activityLogRepository = activityLogRepository;
        this.authTokenService = authTokenService;
    }

    @GetMapping
    public List<CropSale> getMySales(@RequestHeader("X-Auth-Token") String token,
                                     @RequestParam(required = false) Long cropId) {
        User farmer = authTokenService.requireUser(token);
        if (cropId != null) {
            return cropSaleRepository.findByFarmerIdAndCropRecordIdOrderBySaleDateDesc(farmer.getId(), cropId);
        }
        return cropSaleRepository.findByFarmerIdOrderBySaleDateDesc(farmer.getId());
    }

    @PostMapping
    public CropSale createSale(@RequestHeader("X-Auth-Token") String token, @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        Long cropId = Long.valueOf(String.valueOf(req.get("cropRecordId")));
        CropRecord crop = cropRecordRepository.findById(cropId)
                .orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
        if (!crop.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }

        BigDecimal quantity = new BigDecimal(String.valueOf(req.get("quantity")));
        BigDecimal pricePerUnit = new BigDecimal(String.valueOf(req.get("pricePerUnit")));
        BigDecimal totalAmount = quantity.multiply(pricePerUnit);

        CropSale sale = new CropSale();
        sale.setFarmer(farmer);
        sale.setCropRecord(crop);
        sale.setSaleDate(LocalDate.parse(String.valueOf(req.get("saleDate"))));
        sale.setQuantity(quantity);
        sale.setUnit(String.valueOf(req.getOrDefault("unit", "Quintal")));
        sale.setPricePerUnit(pricePerUnit);
        sale.setTotalAmount(totalAmount);
        sale.setBuyerOrMandi(String.valueOf(req.getOrDefault("buyerOrMandi", "Local APMC Mandi")));
        sale.setQualityGrade(String.valueOf(req.getOrDefault("qualityGrade", "")).trim());
        sale.setPaymentStatus(validPaymentStatus(req.get("paymentStatus"), "PENDING"));
        sale.setNotes(String.valueOf(req.getOrDefault("notes", "")));

        CropSale saved = cropSaleRepository.save(sale);
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "ADD_SALE",
                "Recorded sale Rs." + saved.getTotalAmount() + " for " + crop.getCropName() + " at " + saved.getBuyerOrMandi()));
        return saved;
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deleteSale(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User farmer = authTokenService.requireUser(token);
        CropSale sale = cropSaleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sale record not found."));
        if (!sale.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        cropSaleRepository.delete(sale);
        return Map.of("message", "Sale deleted successfully");
    }

    @PatchMapping("/{id}/payment-status")
    public CropSale updatePaymentStatus(@RequestHeader("X-Auth-Token") String token,
                                        @PathVariable Long id,
                                        @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        CropSale sale = cropSaleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sale record not found."));
        if (!sale.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        sale.setPaymentStatus(validPaymentStatus(req.get("paymentStatus"), null));
        return cropSaleRepository.save(sale);
    }

    private String validPaymentStatus(Object value, String fallback) {
        String status = value == null ? fallback : String.valueOf(value).trim().toUpperCase();
        if("RECEIVED".equals(status))status="SETTLED";
        if (!List.of("PENDING", "PARTIAL", "INSURANCE_CLAIM", "SETTLED").contains(status)) {
            throw new IllegalArgumentException("Payment status must be Pending, Partial, Insurance Claim, or Settled.");
        }
        return status;
    }
}
