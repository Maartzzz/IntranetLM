package com.lmoving.intranet.client.dto;
import jakarta.validation.constraints.*;
public record OperationalZoneRequest(@NotBlank @Size(max=30) String code, @NotBlank @Size(max=120) String name, @Size(max=300) String description) {}
