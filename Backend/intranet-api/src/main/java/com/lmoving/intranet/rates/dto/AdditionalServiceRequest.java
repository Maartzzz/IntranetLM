package com.lmoving.intranet.rates.dto;
import jakarta.validation.constraints.*;
public record AdditionalServiceRequest(@NotBlank @Size(max=40) String code,@NotBlank @Size(max=140) String name,@Size(max=500) String description,@NotBlank String billingUnit){}
