package com.lmoving.intranet.rates.dto;
import java.math.BigDecimal; import java.time.LocalDate;
import jakarta.validation.constraints.*;
public record RateQuoteRequest(@NotBlank String rateType,Long serviceId,Long clientId,Long destinationZoneId,Long originZoneId,
 String operationType,Long cargoTypeId,BigDecimal weightKg,BigDecimal volumeM3,@NotNull LocalDate serviceDate){}
