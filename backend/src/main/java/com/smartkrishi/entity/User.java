package com.smartkrishi.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 20)
    private String phone;

    @JsonIgnore
    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String role; // FARMER or ADMIN

    @Column(unique = true, length = 40)
    private String employeeId;

    @Column(name = "farmer_id", unique = true, length = 60)
    private String farmerId;

    @Column(nullable = false, length = 24, columnDefinition = "varchar(24) default 'PENDING'")
    private String kycStatus = "PENDING";

    @Column(length = 100)
    private String village;

    @Column(length = 100)
    private String taluk;

    @Column(length = 100)
    private String district;

    @Column(length = 100)
    private String state;

    @Column(name = "preferred_language", nullable = false, length = 24, columnDefinition = "varchar(24) default 'English'")
    private String preferredLanguage = "English";

    @Column(name = "total_acreage", precision = 12, scale = 2)
    private BigDecimal totalAcreage;

    @JsonIgnore
    @Column(name = "profile_photo_data", columnDefinition = "TEXT")
    private String profilePhotoData;

    @JsonIgnore
    @Column(name = "app_pin_hash", length = 100)
    private String appPinHash;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean deleted = false;

    private LocalDateTime deletedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = farmerId; }
    public String getKycStatus() { return kycStatus == null ? "PENDING" : kycStatus; }
    public void setKycStatus(String kycStatus) { this.kycStatus = kycStatus; }
    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }
    public String getTaluk() { return taluk; }
    public void setTaluk(String taluk) { this.taluk = taluk; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getPreferredLanguage() { return preferredLanguage == null ? "English" : preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
    public BigDecimal getTotalAcreage() { return totalAcreage; }
    public void setTotalAcreage(BigDecimal totalAcreage) { this.totalAcreage = totalAcreage; }
    @JsonIgnore
    public String getProfilePhotoData() { return profilePhotoData; }
    public void setProfilePhotoData(String profilePhotoData) { this.profilePhotoData = profilePhotoData; }
    @JsonIgnore
    public String getAppPinHash() { return appPinHash; }
    public void setAppPinHash(String appPinHash) { this.appPinHash = appPinHash; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public Boolean getDeleted() { return Boolean.TRUE.equals(deleted); }
    public void setDeleted(Boolean deleted) { this.deleted = Boolean.TRUE.equals(deleted); }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
