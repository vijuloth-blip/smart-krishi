package com.smartkrishi.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="farmer_requests", indexes={@Index(name="idx_farmer_request_status", columnList="status")})
public class FarmerRequest {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="farmer_id", nullable=false) private User farmer;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="reviewer_id") private User reviewer;
    private Long cropRecordId;
    @Column(nullable=false, length=32) private String requestType="PRESENT";
    @Column(nullable=false, length=60) private String category;
    @Column(nullable=false, length=160) private String title;
    @Column(nullable=false, length=3000) private String details;
    @Column(nullable=false, length=20) private String priority="NORMAL";
    @Column(nullable=false, length=24) private String status="PENDING_REVIEW";
    @Column(length=1200) private String response;
    @Column(length=40) private String proposedField;
    @Column(length=500) private String proposedValue;
    @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    private LocalDateTime reviewedAt;
    public Long getId(){return id;} public void setId(Long v){id=v;}
    public User getFarmer(){return farmer;} public void setFarmer(User v){farmer=v;}
    public User getReviewer(){return reviewer;} public void setReviewer(User v){reviewer=v;}
    public Long getCropRecordId(){return cropRecordId;} public void setCropRecordId(Long v){cropRecordId=v;}
    public String getRequestType(){return requestType;} public void setRequestType(String v){requestType=v;}
    public String getCategory(){return category;} public void setCategory(String v){category=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getDetails(){return details;} public void setDetails(String v){details=v;}
    public String getPriority(){return priority;} public void setPriority(String v){priority=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public String getResponse(){return response;} public void setResponse(String v){response=v;}
    public String getProposedField(){return proposedField;} public void setProposedField(String v){proposedField=v;}
    public String getProposedValue(){return proposedValue;} public void setProposedValue(String v){proposedValue=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
    public LocalDateTime getReviewedAt(){return reviewedAt;} public void setReviewedAt(LocalDateTime v){reviewedAt=v;}
}
