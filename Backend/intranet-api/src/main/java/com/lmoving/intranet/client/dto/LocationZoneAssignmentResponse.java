package com.lmoving.intranet.client.dto;
import java.time.LocalDateTime;
import com.lmoving.intranet.client.LocationZoneAssignment;
public record LocationZoneAssignmentResponse(Long id,Long locationId,Long zoneId,String zoneCode,String zoneName,LocalDateTime startAt,LocalDateTime endAt,String reason,LocalDateTime createdAt) {
 public static LocationZoneAssignmentResponse from(LocationZoneAssignment a){return new LocationZoneAssignmentResponse(a.getId(),a.getLocation().getId(),a.getZone().getId(),a.getZone().getCode(),a.getZone().getName(),a.getStartAt(),a.getEndAt(),a.getReason(),a.getCreatedAt());}
}
