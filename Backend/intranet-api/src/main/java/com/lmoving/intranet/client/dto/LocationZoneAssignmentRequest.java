package com.lmoving.intranet.client.dto;
import java.time.LocalDateTime;
import jakarta.validation.constraints.*;
public record LocationZoneAssignmentRequest(@NotNull Long zoneId, @NotNull LocalDateTime startAt, @Size(max=300) String reason) {}
