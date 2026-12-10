package com.lmoving.intranet.rates.dto;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
public record RateRangeRequest(@NotBlank @Size(max=30) String code,
 @NotNull @DecimalMin("0.000") BigDecimal minValue,@DecimalMin("0.000") BigDecimal maxValue) {}
