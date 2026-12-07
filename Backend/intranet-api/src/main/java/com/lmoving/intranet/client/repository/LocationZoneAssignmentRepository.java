package com.lmoving.intranet.client.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.lmoving.intranet.client.LocationZoneAssignment;
public interface LocationZoneAssignmentRepository extends JpaRepository<LocationZoneAssignment,Long> {
 Optional<LocationZoneAssignment> findByLocation_IdAndEndAtIsNull(Long locationId);
 boolean existsByZone_IdAndEndAtIsNull(Long zoneId);
 List<LocationZoneAssignment> findAllByLocation_IdOrderByStartAtDesc(Long locationId);
 java.util.Optional<LocationZoneAssignment> findFirstByLocation_IdOrderByStartAtDesc(Long locationId);
}
