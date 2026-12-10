package com.lmoving.intranet.client.dto;
import java.time.LocalDateTime;
import com.lmoving.intranet.client.OperationalZone;
public record OperationalZoneResponse(Long id,String code,String name,String description,boolean active,LocalDateTime createdAt,LocalDateTime updatedAt) {
 public static OperationalZoneResponse from(OperationalZone z){return new OperationalZoneResponse(z.getId(),z.getCode(),z.getName(),z.getDescription(),z.isActive(),z.getCreatedAt(),z.getUpdatedAt());}
}
