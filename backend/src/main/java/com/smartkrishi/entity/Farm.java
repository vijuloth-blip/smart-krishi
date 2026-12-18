package com.smartkrishi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "farms")
public class Farm {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @Column(nullable = false, length = 120)
    private String farmName;

    @Column(nullable = false, length = 120)
    private String location;

    @Column(length = 100)
    private String district;

    @Column(length = 100)
    private String state;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAreaAcres;

    @Column(length = 60)
    private String soilType; // Black Soil, Red Soil, Alluvial, Loamy, Sandy

    @Column(length = 60)
    private String irrigationType; // Borewell, Canal, Drip, Sprinkler, Rainfed

    @Column(length = 80)
    private String surveyNumber;

    @Column(precision = 8, scale = 2)
    private BigDecimal soilNitrogen;

    @Column(precision = 8, scale = 2)
    private BigDecimal soilPhosphorus;

    @Column(precision = 8, scale = 2)
    private BigDecimal soilPotassium;

    @Column(precision = 4, scale = 2)
    private BigDecimal soilPh;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Farm() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getFarmer() { return farmer; }
    public void setFarmer(User farmer) { this.farmer = farmer; }
    public String getFarmName() { return farmName; }
    public void setFarmName(String farmName) { this.farmName = farmName; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public BigDecimal getTotalAreaAcres() { return totalAreaAcres; }
    public void setTotalAreaAcres(BigDecimal totalAreaAcres) { this.totalAreaAcres = totalAreaAcres; }
    public String getSoilType() { return soilType; }
    public void setSoilType(String soilType) { this.soilType = soilType; }
    public String getIrrigationType() { return irrigationType; }
    public void setIrrigationType(String irrigationType) { this.irrigationType = irrigationType; }
    public String getSurveyNumber() { return surveyNumber; }
    public void setSurveyNumber(String surveyNumber) { this.surveyNumber = surveyNumber; }
    public BigDecimal getSoilNitrogen() { return soilNitrogen; }
    public void setSoilNitrogen(BigDecimal soilNitrogen) { this.soilNitrogen = soilNitrogen; }
    public BigDecimal getSoilPhosphorus() { return soilPhosphorus; }
    public void setSoilPhosphorus(BigDecimal soilPhosphorus) { this.soilPhosphorus = soilPhosphorus; }
    public BigDecimal getSoilPotassium() { return soilPotassium; }
    public void setSoilPotassium(BigDecimal soilPotassium) { this.soilPotassium = soilPotassium; }
    public BigDecimal getSoilPh() { return soilPh; }
    public void setSoilPh(BigDecimal soilPh) { this.soilPh = soilPh; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
