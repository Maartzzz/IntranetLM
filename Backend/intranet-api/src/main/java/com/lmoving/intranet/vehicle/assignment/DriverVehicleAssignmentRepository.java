package com.lmoving.intranet.vehicle.assignment;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverVehicleAssignmentRepository extends JpaRepository<DriverVehicleAssignment, Long> {
    List<DriverVehicleAssignment> findAllByOrderByStartAtDescIdDesc();
    List<DriverVehicleAssignment> findAllByEndAtIsNullAndStartAtLessThanEqualOrderByStartAtDescIdDesc(java.time.LocalDateTime now);
    List<DriverVehicleAssignment> findAllByVehicle_IdAndEndAtIsNullAndHabitualTrue(Long vehicleId);
    java.util.Optional<DriverVehicleAssignment> findFirstByVehicle_IdAndEndAtIsNullAndHabitualTrueAndStartAtLessThanEqualOrderByStartAtDescIdDesc(Long vehicleId, java.time.LocalDateTime now);
    boolean existsByDriver_IdAndVehicle_IdAndEndAtIsNull(Long driverId, Long vehicleId);
    boolean existsByVehicle_IdAndEndAtIsNullAndStartAtLessThanEqualAndDriver_IdNot(Long vehicleId, java.time.LocalDateTime now, Long driverId);
    boolean existsByDriver_IdAndEndAtIsNullAndStartAtLessThanEqualAndVehicle_IdNot(Long driverId, java.time.LocalDateTime now, Long vehicleId);
    boolean existsByVehicle_IdAndEndAtIsNullAndDriver_IdNot(Long vehicleId, Long driverId);
    boolean existsByDriver_IdAndEndAtIsNullAndVehicle_IdNot(Long driverId, Long vehicleId);
}
