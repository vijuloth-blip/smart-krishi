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
        requireFarmer(farmer);
        if (cropId != null) {
            CropRecord crop = cropRecordRepository.findById(cropId).orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
            if (!crop.getFarmer().getId().equals(farmer.getId())) throw new SecurityException("Access denied.");
            return cropSaleRepository.findByFarmerIdAndCropRecordIdOrderBySaleDateDesc(farmer.getId(), cropId);
        }
        return cropSaleRepository.findByFarmerIdOrderBySaleDateDesc(farmer.getId());
    }

    @PostMapping
    public CropSale createSale(@RequestHeader("X-Auth-Token") String token, @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        Long cropId = Long.valueOf(String.valueOf(req.get("cropRecordId")));
        CropRecord crop = cropRecordRepository.findById(cropId)
                .orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
        if (!crop.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }

        BigDecimal quantity = new BigDecimal(String.valueOf(req.get("quantity")));
        BigDecimal pricePerUnit = new BigDecimal(String.valueOf(req.get("pricePerUnit")));
        BigDecimal totalAmount = quantity.multiply(pricePerUnit);
        if (quantity.signum() <= 0 || pricePerUnit.signum() <= 0) throw new IllegalArgumentException("Sale quantity and price must be greater than zero.");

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
        validateSale(sale);

        CropSale saved = cropSaleRepository.save(sale);
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "ADD_SALE",
                "Recorded sale Rs." + saved.getTotalAmount() + " for " + crop.getCropName() + " at " + saved.getBuyerOrMandi()));
        return saved;
    }

    @PutMapping("/{id}")
    public CropSale updateSale(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id,
                               @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        CropSale sale = cropSaleRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Sale record not found."));
        if (!sale.getFarmer().getId().equals(farmer.getId())) throw new SecurityException("Access denied.");
        if (req.get("cropRecordId") != null) {
            CropRecord crop = cropRecordRepository.findById(Long.valueOf(String.valueOf(req.get("cropRecordId"))))
                    .orElseThrow(() -> new IllegalArgumentException("Crop record not found."));
            if (!crop.getFarmer().getId().equals(farmer.getId())) throw new SecurityException("Access denied to selected crop.");
            sale.setCropRecord(crop);
        }
        if (req.get("saleDate") != null) sale.setSaleDate(LocalDate.parse(String.valueOf(req.get("saleDate"))));
        if (req.get("quantity") != null) sale.setQuantity(new BigDecimal(String.valueOf(req.get("quantity"))));
        if (req.get("pricePerUnit") != null) sale.setPricePerUnit(new BigDecimal(String.valueOf(req.get("pricePerUnit"))));
        if (req.get("unit") != null) sale.setUnit(String.valueOf(req.get("unit")));
        if (req.containsKey("buyerOrMandi")) sale.setBuyerOrMandi(String.valueOf(req.getOrDefault("buyerOrMandi", "")));
        if (req.containsKey("qualityGrade")) sale.setQualityGrade(String.valueOf(req.getOrDefault("qualityGrade", "")));
        if (req.containsKey("paymentStatus")) sale.setPaymentStatus(validPaymentStatus(req.get("paymentStatus"), null));
        if (req.containsKey("notes")) sale.setNotes(String.valueOf(req.getOrDefault("notes", "")));
        validateSale(sale);
        sale.setTotalAmount(sale.getQuantity().multiply(sale.getPricePerUnit()));
        CropSale saved = cropSaleRepository.save(sale);
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "EDIT_SALE", "Updated sale record #" + id));
        return saved;
    }

    @DeleteMapping("/{id}")
    public Map<String, String> deleteSale(@RequestHeader("X-Auth-Token") String token, @PathVariable Long id) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        CropSale sale = cropSaleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sale record not found."));
        if (!sale.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "DELETE_SALE", "Deleted sale record #" + id + " (₹" + sale.getTotalAmount() + ")"));
        cropSaleRepository.delete(sale);
        return Map.of("message", "Sale deleted successfully");
    }

    @PatchMapping("/{id}/payment-status")
    public CropSale updatePaymentStatus(@RequestHeader("X-Auth-Token") String token,
                                        @PathVariable Long id,
                                        @RequestBody Map<String, Object> req) {
        User farmer = authTokenService.requireUser(token);
        requireFarmer(farmer);
        CropSale sale = cropSaleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sale record not found."));
        if (!sale.getFarmer().getId().equals(farmer.getId())) {
            throw new SecurityException("Access denied.");
        }
        activityLogRepository.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "SALE_PAYMENT_STATUS", "Updated payment status for sale #" + id + " to " + req.get("paymentStatus")));
        sale.setPaymentStatus(validPaymentStatus(req.get("paymentStatus"), null));
        return cropSaleRepository.save(sale);
    }

    private void validateSale(CropSale sale) {
        if (sale.getSaleDate() == null || sale.getSaleDate().isAfter(LocalDate.now())) throw new IllegalArgumentException("Choose a valid sale date that is not in the future.");
        if (sale.getQuantity() == null || sale.getQuantity().signum() <= 0) throw new IllegalArgumentException("Sale quantity must be greater than zero.");
        if (sale.getPricePerUnit() == null || sale.getPricePerUnit().signum() <= 0) throw new IllegalArgumentException("Sale price must be greater than zero.");
        if (sale.getUnit() == null || !List.of("Kg", "Quintal", "Ton", "Bag").contains(sale.getUnit())) throw new IllegalArgumentException("Choose a supported sale unit.");
    }

    private void requireFarmer(User user) {
        if (!"FARMER".equalsIgnoreCase(user.getRole())) throw new SecurityException("Farmer account required.");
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
