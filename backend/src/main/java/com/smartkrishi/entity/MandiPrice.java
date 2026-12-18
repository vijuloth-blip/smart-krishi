package com.smartkrishi.entity;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.LocalDate; import java.time.LocalDateTime;
@Entity @Table(name="verified_mandi_prices",indexes={@Index(name="idx_verified_mandi_date",columnList="price_date")})
public class MandiPrice {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="verified_by",nullable=false) private User verifiedBy;
 @Column(nullable=false,length=100) private String state; @Column(nullable=false,length=100) private String district; @Column(nullable=false,length=100) private String market;
 @Column(nullable=false,length=100) private String commodity; @Column(length=100) private String variety;
 @Column(nullable=false,length=20,columnDefinition="varchar(20) default 'MANDI'") private String priceType="MANDI";
 @Column(nullable=false,precision=12,scale=2) private BigDecimal minPrice; @Column(nullable=false,precision=12,scale=2) private BigDecimal modalPrice; @Column(nullable=false,precision=12,scale=2) private BigDecimal maxPrice;
 @Column(nullable=false,length=20) private String unit="INR/quintal"; @Column(nullable=false,length=120) private String sourceName; @Column(length=600) private String sourceUrl;
 @Column(nullable=false) private LocalDate priceDate; @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
 @Column(nullable=false, columnDefinition="boolean default true") private Boolean active=true;
 public Long getId(){return id;} public void setId(Long v){id=v;} public User getVerifiedBy(){return verifiedBy;} public void setVerifiedBy(User v){verifiedBy=v;}
 public String getState(){return state;} public void setState(String v){state=v;} public String getDistrict(){return district;} public void setDistrict(String v){district=v;} public String getMarket(){return market;} public void setMarket(String v){market=v;}
 public String getCommodity(){return commodity;} public void setCommodity(String v){commodity=v;} public String getVariety(){return variety;} public void setVariety(String v){variety=v;} public String getPriceType(){return priceType;} public void setPriceType(String v){priceType=v;}
 public BigDecimal getMinPrice(){return minPrice;} public void setMinPrice(BigDecimal v){minPrice=v;} public BigDecimal getModalPrice(){return modalPrice;} public void setModalPrice(BigDecimal v){modalPrice=v;} public BigDecimal getMaxPrice(){return maxPrice;} public void setMaxPrice(BigDecimal v){maxPrice=v;}
 public String getUnit(){return unit;} public void setUnit(String v){unit=v;} public String getSourceName(){return sourceName;} public void setSourceName(String v){sourceName=v;} public String getSourceUrl(){return sourceUrl;} public void setSourceUrl(String v){sourceUrl=v;}
 public LocalDate getPriceDate(){return priceDate;} public void setPriceDate(LocalDate v){priceDate=v;} public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
 public Boolean getActive(){return Boolean.TRUE.equals(active);} public void setActive(Boolean v){active=Boolean.TRUE.equals(v);}
}
