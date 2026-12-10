package com.lmoving.intranet.rates.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "additional_services")
public class AdditionalService {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=40) private String code;
    @Column(nullable=false, length=140) private String name;
    @Column(length=500) private String description;
    @Column(name="billing_unit", nullable=false, length=20) private String billingUnit;
    @Column(nullable=false) private boolean active=true;
    @Column(name="created_at", nullable=false, updatable=false) private LocalDateTime createdAt;
    @Column(name="updated_at", nullable=false) private LocalDateTime updatedAt;
    public AdditionalService() {}
    @PrePersist void onCreate(){LocalDateTime n=LocalDateTime.now();createdAt=n;updatedAt=n;}
    @PreUpdate void onUpdate(){updatedAt=LocalDateTime.now();}
    public Long getId(){return id;} public String getCode(){return code;} public void setCode(String v){code=v;}
    public String getName(){return name;} public void setName(String v){name=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public String getBillingUnit(){return billingUnit;} public void setBillingUnit(String v){billingUnit=v;} public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
}
