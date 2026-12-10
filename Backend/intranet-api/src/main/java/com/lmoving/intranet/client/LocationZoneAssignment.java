package com.lmoving.intranet.client;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "location_zone_assignments")
public class LocationZoneAssignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="location_id", nullable=false) private Location location;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="zone_id", nullable=false) private OperationalZone zone;
    @Column(name="start_at", nullable=false) private LocalDateTime startAt;
    @Column(name="end_at") private LocalDateTime endAt;
    @Column(length=300) private String reason;
    @Column(name="created_at", nullable=false, updatable=false) private LocalDateTime createdAt;
    @Column(name="created_by", length=50) private String createdBy;
    public LocationZoneAssignment() {}
    @PrePersist protected void onCreate(){createdAt=LocalDateTime.now();}
    public Long getId(){return id;} public Location getLocation(){return location;} public void setLocation(Location v){location=v;}
    public OperationalZone getZone(){return zone;} public void setZone(OperationalZone v){zone=v;}
    public LocalDateTime getStartAt(){return startAt;} public void setStartAt(LocalDateTime v){startAt=v;}
    public LocalDateTime getEndAt(){return endAt;} public void setEndAt(LocalDateTime v){endAt=v;}
    public String getReason(){return reason;} public void setReason(String v){reason=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public String getCreatedBy(){return createdBy;} public void setCreatedBy(String v){createdBy=v;}
}
