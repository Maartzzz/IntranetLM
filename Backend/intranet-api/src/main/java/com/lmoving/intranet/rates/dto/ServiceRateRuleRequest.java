package com.lmoving.intranet.rates.dto;
import java.math.BigDecimal; import java.time.LocalDate;
import jakarta.validation.constraints.*;
public record ServiceRateRuleRequest(
 @NotBlank String rateType, Long serviceId, Long clientId, Long destinationZoneId, Long originZoneId,
 String operationType, Long cargoTypeId, Long weightRangeId, Long volumeRangeId,
 @NotBlank String billingUnit, @NotNull @DecimalMin("0.0001") BigDecimal price,
 @NotBlank @Pattern(regexp="PEN|USD") String currency, @NotNull LocalDate effectiveFrom,
 LocalDate effectiveTo, String notes){}
