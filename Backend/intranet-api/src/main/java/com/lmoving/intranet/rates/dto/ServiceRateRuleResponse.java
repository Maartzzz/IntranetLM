package com.lmoving.intranet.rates.dto;
import java.math.BigDecimal; import java.time.LocalDate;
public record ServiceRateRuleResponse(Long id,String rateType,Long serviceId,String serviceName,Long clientId,String clientName,
 Long destinationZoneId,String destinationZoneName,Long originZoneId,String originZoneName,String operationType,
 Long cargoTypeId,String cargoTypeName,Long weightRangeId,String weightRangeName,BigDecimal minWeightKg,BigDecimal maxWeightKg,
 Long volumeRangeId,String volumeRangeName,BigDecimal minVolumeM3,BigDecimal maxVolumeM3,
 String billingUnit,BigDecimal price,String currency,LocalDate effectiveFrom,LocalDate effectiveTo,boolean active,String notes){}
