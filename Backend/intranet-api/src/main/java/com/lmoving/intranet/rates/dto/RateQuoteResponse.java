package com.lmoving.intranet.rates.dto;
import java.math.BigDecimal; import java.time.LocalDate;
public record RateQuoteResponse(Long rateRuleId,String rateType,String serviceName,String clientName,String destinationZoneName,
 String billingUnit,BigDecimal price,String currency,LocalDate serviceDate,String matchLevel,String message){}
