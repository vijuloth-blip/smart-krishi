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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "cold_storage_bookings", indexes = {
        @Index(name = "idx_storage_bookings_goal", columnList = "goal_id"),
        @Index(name = "idx_storage_bookings_farmer", columnList = "farmer_id")
})
public class ColdStorageBooking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "goal_id", nullable = false)
    private FutureGoal goal;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @Column(name = "facility_name", nullable = false, length = 150)
    private String facilityName;

    @Column(name = "quantity_qtl", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantityQtl;

    @Column(name = "storage_start", nullable = false)
    private LocalDate storageStart;

    @Column(name = "storage_end", nullable = false)
    private LocalDate storageEnd;

    @Column(nullable = false, length = 24)
    private String status = "REQUESTED";

    @Column(length = 1200)
    private String response;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public FutureGoal getGoal() { return goal; }
    public void setGoal(FutureGoal goal) { this.goal = goal; }
    public User getFarmer() { return farmer; }
    public void setFarmer(User farmer) { this.farmer = farmer; }
    public String getFacilityName() { return facilityName; }
    public void setFacilityName(String facilityName) { this.facilityName = facilityName; }
    public BigDecimal getQuantityQtl() { return quantityQtl; }
    public void setQuantityQtl(BigDecimal quantityQtl) { this.quantityQtl = quantityQtl; }
    public LocalDate getStorageStart() { return storageStart; }
    public void setStorageStart(LocalDate storageStart) { this.storageStart = storageStart; }
    public LocalDate getStorageEnd() { return storageEnd; }
    public void setStorageEnd(LocalDate storageEnd) { this.storageEnd = storageEnd; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
