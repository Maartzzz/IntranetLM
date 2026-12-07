package com.lmoving.intranet.rates.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="weight_ranges")
public class WeightRange {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(nullable=false,unique=true,length=30) private String code;
  @Column(name="min_value",nullable=false,precision=14,scale=3) private BigDecimal minValue;
  @Column(name="max_value",precision=14,scale=3) private BigDecimal maxValue;
  @Column(nullable=false) private boolean active=true;
  public WeightRange(){}
  public Long getId(){return id;} public String getCode(){return code;} public void setCode(String v){code=v;}
  public BigDecimal getMinValue(){return minValue;} public void setMinValue(BigDecimal v){minValue=v;}
  public BigDecimal getMaxValue(){return maxValue;} public void setMaxValue(BigDecimal v){maxValue=v;}
  public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
}
