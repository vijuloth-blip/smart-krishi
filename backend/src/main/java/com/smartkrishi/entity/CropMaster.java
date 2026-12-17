package com.smartkrishi.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "crop_master")
public class CropMaster {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String cropName;

    @Column(nullable = false, length = 60)
    private String cropType; // Cereal, Vegetable, Pulse, Oilseed, Cash Crop, Fruit

    @Column(length = 40)
    private String idealSeason; // Kharif, Rabi, Zaid, All Season

    private Integer durationDays;

    @Column(length = 80)
    private String recommendedSoil;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private Boolean active = true;

    public CropMaster() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCropName() { return cropName; }
    public void setCropName(String cropName) { this.cropName = cropName; }
    public String getCropType() { return cropType; }
    public void setCropType(String cropType) { this.cropType = cropType; }
    public String getIdealSeason() { return idealSeason; }
    public void setIdealSeason(String idealSeason) { this.idealSeason = idealSeason; }
    public Integer getDurationDays() { return durationDays; }
    public void setDurationDays(Integer durationDays) { this.durationDays = durationDays; }
    public String getRecommendedSoil() { return recommendedSoil; }
    public void setRecommendedSoil(String recommendedSoil) { this.recommendedSoil = recommendedSoil; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
