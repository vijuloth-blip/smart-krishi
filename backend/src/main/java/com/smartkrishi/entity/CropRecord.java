package com.smartkrishi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "crop_records")
public class CropRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "farm_id", nullable = false)
    private Farm farm;

    @Column(nullable = false, length = 100)
    private String cropName;

    @Column(length = 100)
    private String variety;

    @Column(nullable = false, length = 30)
    private String season; // Kharif, Rabi, Zaid

    @Column(nullable = false)
    private LocalDate sowingDate;

    private LocalDate expectedHarvestDate;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal cultivatedAreaAcres;

    @Column(nullable = false, length = 30)
    private String status = "GROWING"; // GROWING, HARVESTED, SOLD

    @Column(nullable=false, columnDefinition="boolean default false")
    private Boolean historicalEntry = false;

    private LocalDateTime lockedAt;

    @Column(length = 30)
    private String growthStage;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public CropRecord() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getFarmer() { return farmer; }
    public void setFarmer(User farmer) { this.farmer = farmer; }
    public Farm getFarm() { return farm; }
    public void setFarm(Farm farm) { this.farm = farm; }
    public String getCropName() { return cropName; }
    public void setCropName(String cropName) { this.cropName = cropName; }
    public String getVariety() { return variety; }
    public void setVariety(String variety) { this.variety = variety; }
    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }
    public LocalDate getSowingDate() { return sowingDate; }
    public void setSowingDate(LocalDate sowingDate) { this.sowingDate = sowingDate; }
    public LocalDate getExpectedHarvestDate() { return expectedHarvestDate; }
    public void setExpectedHarvestDate(LocalDate expectedHarvestDate) { this.expectedHarvestDate = expectedHarvestDate; }
    public BigDecimal getCultivatedAreaAcres() { return cultivatedAreaAcres; }
    public void setCultivatedAreaAcres(BigDecimal cultivatedAreaAcres) { this.cultivatedAreaAcres = cultivatedAreaAcres; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Boolean getHistoricalEntry() { return Boolean.TRUE.equals(historicalEntry); }
    public void setHistoricalEntry(Boolean historicalEntry) { this.historicalEntry = Boolean.TRUE.equals(historicalEntry); }
    public LocalDateTime getLockedAt() { return lockedAt; }
    public void setLockedAt(LocalDateTime lockedAt) { this.lockedAt = lockedAt; }
    public String getGrowthStage() { return growthStage; }
    public void setGrowthStage(String growthStage) { this.growthStage = growthStage; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
