package com.lmoving.intranet.rates.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.lmoving.intranet.client.Client;
import com.lmoving.intranet.client.OperationalZone;
import com.lmoving.intranet.cargotype.CargoType;
import jakarta.persistence.*;

@Entity
@Table(name="service_rate_rules")
public class ServiceRateRule {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="rate_type",nullable=false,length=15) private String rateType;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="service_id") private AdditionalService service;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="client_id") private Client client;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="destination_zone_id") private OperationalZone destinationZone;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="origin_zone_id") private OperationalZone originZone;
 @Column(name="operation_type",length=20) private String operationType;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="cargo_type_id") private CargoType cargoType;
 @Column(name="container_type",length=20) private String containerType; // legado, ya no se utiliza
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="weight_range_id") private WeightRange weightRange;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="volume_range_id") private VolumeRange volumeRange;
 @Column(name="min_weight_kg",precision=14,scale=3) private BigDecimal minWeightKg;
 @Column(name="max_weight_kg",precision=14,scale=3) private BigDecimal maxWeightKg;
 @Column(name="billing_unit",nullable=false,length=20) private String billingUnit;
 @Column(nullable=false,precision=14,scale=4) private BigDecimal price;
 @Column(nullable=false,length=3) private String currency;
 @Column(name="effective_from",nullable=false) private LocalDate effectiveFrom;
 @Column(name="effective_to") private LocalDate effectiveTo;
 @Column(nullable=false) private boolean active=true;
 @Column(length=500) private String notes;
 @Column(name="created_at",nullable=false,updatable=false) private LocalDateTime createdAt;
 @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt;
 public ServiceRateRule(){}
 @PrePersist void onCreate(){LocalDateTime n=LocalDateTime.now();createdAt=n;updatedAt=n;}
 @PreUpdate void onUpdate(){updatedAt=LocalDateTime.now();}
 public Long getId(){return id;} public String getRateType(){return rateType;} public void setRateType(String v){rateType=v;}
 public AdditionalService getService(){return service;} public void setService(AdditionalService v){service=v;} public Client getClient(){return client;} public void setClient(Client v){client=v;}
 public OperationalZone getDestinationZone(){return destinationZone;} public void setDestinationZone(OperationalZone v){destinationZone=v;} public OperationalZone getOriginZone(){return originZone;} public void setOriginZone(OperationalZone v){originZone=v;}
 public String getOperationType(){return operationType;} public void setOperationType(String v){operationType=v;} public CargoType getCargoType(){return cargoType;} public void setCargoType(CargoType v){cargoType=v;}
 public String getContainerType(){return containerType;} public void setContainerType(String v){containerType=v;}
 public WeightRange getWeightRange(){return weightRange;} public void setWeightRange(WeightRange v){weightRange=v;}
 public VolumeRange getVolumeRange(){return volumeRange;} public void setVolumeRange(VolumeRange v){volumeRange=v;} public BigDecimal getMinWeightKg(){return minWeightKg;} public void setMinWeightKg(BigDecimal v){minWeightKg=v;}
 public BigDecimal getMaxWeightKg(){return maxWeightKg;} public void setMaxWeightKg(BigDecimal v){maxWeightKg=v;} public String getBillingUnit(){return billingUnit;} public void setBillingUnit(String v){billingUnit=v;}
 public BigDecimal getPrice(){return price;} public void setPrice(BigDecimal v){price=v;} public String getCurrency(){return currency;} public void setCurrency(String v){currency=v;}
 public LocalDate getEffectiveFrom(){return effectiveFrom;} public void setEffectiveFrom(LocalDate v){effectiveFrom=v;} public LocalDate getEffectiveTo(){return effectiveTo;} public void setEffectiveTo(LocalDate v){effectiveTo=v;}
 public boolean isActive(){return active;} public void setActive(boolean v){active=v;} public String getNotes(){return notes;} public void setNotes(String v){notes=v;}
 public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
}
