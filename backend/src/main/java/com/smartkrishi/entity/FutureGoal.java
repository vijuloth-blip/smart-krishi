package com.smartkrishi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "future_goals", indexes = {
        @Index(name = "idx_future_goals_farmer", columnList = "farmer_id"),
        @Index(name = "idx_future_goals_target", columnList = "target_year, target_season")
})
public class FutureGoal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "farm_id")
    private Farm farm;

    @Column(nullable = false, length = 100)
    private String cropName;

    @Column(nullable = false, length = 40)
    private String cropCategory;

    @Column(name = "target_season", nullable = false, length = 24)
    private String targetSeason;

    @Column(name = "target_year", nullable = false)
    private Integer targetYear;

    @Column(name = "seed_budget_inr", nullable = false, precision = 14, scale = 2)
    private BigDecimal seedBudgetInr = BigDecimal.ZERO;

    @Column(name = "fertilizer_budget_inr", nullable = false, precision = 14, scale = 2)
    private BigDecimal fertilizerBudgetInr = BigDecimal.ZERO;

    @Column(name = "labor_budget_inr", nullable = false, precision = 14, scale = 2)
    private BigDecimal laborBudgetInr = BigDecimal.ZERO;

    @Column(name = "irrigation_budget_inr", nullable = false, precision = 14, scale = 2)
    private BigDecimal irrigationBudgetInr = BigDecimal.ZERO;

    @Column(name = "projected_yield_qtl", precision = 12, scale = 2)
    private BigDecimal projectedYieldQtl;

    @Column(name = "estimated_net_profit_inr", precision = 14, scale = 2)
    private BigDecimal estimatedNetProfitInr;

    @Column(nullable = false, length = 24)
    private String status = "PLANNED";

    @Column(length = 2000)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public User getFarmer() { return farmer; }
    public void setFarmer(User farmer) { this.farmer = farmer; }
    public Farm getFarm() { return farm; }
    public void setFarm(Farm farm) { this.farm = farm; }
    public String getCropName() { return cropName; }
    public void setCropName(String cropName) { this.cropName = cropName; }
    public String getCropCategory() { return cropCategory; }
    public void setCropCategory(String cropCategory) { this.cropCategory = cropCategory; }
    public String getTargetSeason() { return targetSeason; }
    public void setTargetSeason(String targetSeason) { this.targetSeason = targetSeason; }
    public Integer getTargetYear() { return targetYear; }
    public void setTargetYear(Integer targetYear) { this.targetYear = targetYear; }
    public BigDecimal getSeedBudgetInr() { return seedBudgetInr; }
    public void setSeedBudgetInr(BigDecimal seedBudgetInr) { this.seedBudgetInr = seedBudgetInr; }
    public BigDecimal getFertilizerBudgetInr() { return fertilizerBudgetInr; }
    public void setFertilizerBudgetInr(BigDecimal fertilizerBudgetInr) { this.fertilizerBudgetInr = fertilizerBudgetInr; }
    public BigDecimal getLaborBudgetInr() { return laborBudgetInr; }
    public void setLaborBudgetInr(BigDecimal laborBudgetInr) { this.laborBudgetInr = laborBudgetInr; }
    public BigDecimal getIrrigationBudgetInr() { return irrigationBudgetInr; }
    public void setIrrigationBudgetInr(BigDecimal irrigationBudgetInr) { this.irrigationBudgetInr = irrigationBudgetInr; }
    public BigDecimal getProjectedYieldQtl() { return projectedYieldQtl; }
    public void setProjectedYieldQtl(BigDecimal projectedYieldQtl) { this.projectedYieldQtl = projectedYieldQtl; }
    public BigDecimal getEstimatedNetProfitInr() { return estimatedNetProfitInr; }
    public void setEstimatedNetProfitInr(BigDecimal estimatedNetProfitInr) { this.estimatedNetProfitInr = estimatedNetProfitInr; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
