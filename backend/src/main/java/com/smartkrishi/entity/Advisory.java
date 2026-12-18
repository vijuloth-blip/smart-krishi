package com.smartkrishi.entity;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="advisories")
public class Advisory {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="created_by",nullable=false) private User createdBy;
 @Column(nullable=false,length=30) private String category;
 @Column(nullable=false,length=160) private String title;
 @Column(nullable=false,length=3000) private String message;
 @Column(length=100) private String state;
 @Column(length=100) private String district;
 @Column(length=100) private String crop;
 @Column(length=20) private String language="English";
 @Column(nullable=false) private Boolean active=true;
 private LocalDateTime expiresAt;
 @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
 public Long getId(){return id;} public void setId(Long v){id=v;} public User getCreatedBy(){return createdBy;} public void setCreatedBy(User v){createdBy=v;}
 public String getCategory(){return category;} public void setCategory(String v){category=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;}
 public String getMessage(){return message;} public void setMessage(String v){message=v;} public String getState(){return state;} public void setState(String v){state=v;}
 public String getDistrict(){return district;} public void setDistrict(String v){district=v;} public String getCrop(){return crop;} public void setCrop(String v){crop=v;}
 public String getLanguage(){return language;} public void setLanguage(String v){language=v;} public Boolean getActive(){return active;} public void setActive(Boolean v){active=v;}
 public LocalDateTime getExpiresAt(){return expiresAt;} public void setExpiresAt(LocalDateTime v){expiresAt=v;} public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
}
