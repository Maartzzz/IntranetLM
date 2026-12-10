package com.lmoving.intranet.vehicle.assignment;

import com.lmoving.intranet.audit.AuditLogService;
import com.lmoving.intranet.driver.Driver;
import com.lmoving.intranet.driver.DriverRepository;
import com.lmoving.intranet.vehicle.Vehicle;
import com.lmoving.intranet.vehicle.VehicleRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class DriverVehicleAssignmentService {
    private static final Set<String> ALLOWED_REASONS = Set.of("ASIGNACION", "TURNO", "REASIGNACION", "REEMPLAZO", "OTRO");
    private final DriverVehicleAssignmentRepository assignments;
    private final DriverRepository drivers;
    private final VehicleRepository vehicles;
    private final AuditLogService audit;

    public DriverVehicleAssignmentService(DriverVehicleAssignmentRepository assignments,
            DriverRepository drivers, VehicleRepository vehicles, AuditLogService audit) {
        this.assignments = assignments;
        this.drivers = drivers;
        this.vehicles = vehicles;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<DriverVehicleAssignmentDtos.DriverOption> driverOptions() {
        return drivers.findAll().stream()
                .filter(Driver::isActive)
                .filter(d -> d.getUser() != null && d.getUser().isActive())
                .map(d -> new DriverVehicleAssignmentDtos.DriverOption(
                        d.getId(), d.getUser().getUsername(),
                        (d.getUser().getFirstName() + " " + d.getUser().getLastName()).trim(),
                        d.getLicenseNumber()))
                .toList();
    }

    @Transactional(readOnly = true)
    public DriverVehicleAssignmentDtos.DriverOption habitualDriver(Long vehicleId) {
        DriverVehicleAssignment assignment = assignments
                .findFirstByVehicle_IdAndEndAtIsNullAndHabitualTrueAndStartAtLessThanEqualOrderByStartAtDescIdDesc(
                        vehicleId, LocalDateTime.now())
                .orElse(null);
        if (assignment == null) return null;
        Driver driver = assignment.getDriver();
        if (!driver.isActive() || driver.getUser() == null || !driver.getUser().isActive()) return null;
        return new DriverVehicleAssignmentDtos.DriverOption(driver.getId(), driver.getUser().getUsername(),
                (driver.getUser().getFirstName() + " " + driver.getUser().getLastName()).trim(),
                driver.getLicenseNumber());
    }

    @Transactional(readOnly = true)
    public List<DriverVehicleAssignmentDtos.AssignmentResponse> history(boolean activeOnly) {
        List<DriverVehicleAssignment> rows = activeOnly
                ? assignments.findAllByEndAtIsNullAndStartAtLessThanEqualOrderByStartAtDescIdDesc(LocalDateTime.now())
                : assignments.findAllByOrderByStartAtDescIdDesc();
        return rows.stream().map(a -> response(a, List.of())).toList();
    }

    public DriverVehicleAssignmentDtos.AssignmentResponse create(
            DriverVehicleAssignmentDtos.AssignmentRequest request) {
        if (request.driverId() == null || request.vehicleId() == null)
            throw bad("Debe seleccionar un chofer y un vehículo");

        Driver driver = drivers.findById(request.driverId())
                .orElseThrow(() -> missing("Chofer no encontrado"));
        Vehicle vehicle = vehicles.findById(request.vehicleId())
                .orElseThrow(() -> missing("Vehículo no encontrado"));

        if (!driver.isActive() || driver.getUser() == null || !driver.getUser().isActive())
            throw bad("El chofer debe estar activo para recibir asignaciones");
        if (!vehicle.isActive())
            throw bad("El vehículo debe estar activo para recibir asignaciones");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = request.startAt() == null ? now : request.startAt();
        String reason = request.reason() == null || request.reason().isBlank() ? "ASIGNACION" : request.reason().trim();
        if (reason.length() > 40 || !ALLOWED_REASONS.contains(reason))
            throw bad("El motivo de asignación no es válido. Selecciona una opción del catálogo");
        if (request.habitual() && start.isAfter(now))
            throw bad("El chofer habitual debe tener una asignación vigente desde la fecha actual");

        if (assignments.existsByDriver_IdAndVehicle_IdAndEndAtIsNull(driver.getId(), vehicle.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una asignación vigente de este chofer a este vehículo");

        List<String> warnings = new ArrayList<>();
        if (assignments.existsByVehicle_IdAndEndAtIsNullAndStartAtLessThanEqualAndDriver_IdNot(vehicle.getId(), now, driver.getId()))
            warnings.add("El vehículo ya tiene otro chofer con asignación vigente. Se permite mantener ambas asignaciones.");
        if (assignments.existsByDriver_IdAndEndAtIsNullAndStartAtLessThanEqualAndVehicle_IdNot(driver.getId(), now, vehicle.getId()))
            warnings.add("El chofer ya tiene otro vehículo con asignación vigente. Se permite mantener ambas asignaciones.");

        DriverVehicleAssignment entity = new DriverVehicleAssignment();
        entity.setDriver(driver);
        entity.setVehicle(vehicle);
        entity.setStartAt(start);
        entity.setReason(reason);
        entity.setHabitual(request.habitual());
        if (request.habitual()) {
            for (DriverVehicleAssignment previous : assignments.findAllByVehicle_IdAndEndAtIsNullAndHabitualTrue(vehicle.getId())) {
                previous.setHabitual(false);
                assignments.save(previous);
                audit.registrar("FLOTA", "ASIGNACION_CHOFER_VEHICULO", previous.getId(), "UNSET_HABITUAL",
                        "Se reemplazó la referencia habitual del vehículo " + vehicle.getPlate(),
                        previous.getDriver().getUser().getUsername(), driver.getUser().getUsername());
            }
            assignments.flush();
        }
        entity.setObservations(request.observations());
        DriverVehicleAssignment saved;
        try {
            saved = assignments.saveAndFlush(entity);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La asignación ya existe o la unidad ya tiene otro chofer habitual", ex);
        }
        audit.registrar("FLOTA", "ASIGNACION_CHOFER_VEHICULO", saved.getId(), "CREATED",
                "Se asignó el chofer " + driver.getUser().getUsername() + " al vehículo " + vehicle.getPlate(),
                null, driver.getUser().getUsername() + " / " + vehicle.getPlate() + " / " + start);
        return response(saved, warnings);
    }

    public DriverVehicleAssignmentDtos.AssignmentResponse markHabitual(Long id) {
        DriverVehicleAssignment selected = assignments.findById(id)
                .orElseThrow(() -> missing("Asignación no encontrada"));
        LocalDateTime now = LocalDateTime.now();
        if (selected.getEndAt() != null || selected.getStartAt().isAfter(now))
            throw bad("Solo se puede marcar como habitual una asignación vigente");
        if (!selected.getDriver().isActive() || selected.getDriver().getUser() == null
                || !selected.getDriver().getUser().isActive() || !selected.getVehicle().isActive())
            throw bad("El chofer y el vehículo deben estar activos para definir la referencia habitual");
        for (DriverVehicleAssignment previous : assignments.findAllByVehicle_IdAndEndAtIsNullAndHabitualTrue(
                selected.getVehicle().getId())) {
            if (!previous.getId().equals(selected.getId())) {
                previous.setHabitual(false);
                assignments.save(previous);
                audit.registrar("FLOTA", "ASIGNACION_CHOFER_VEHICULO", previous.getId(), "UNSET_HABITUAL",
                        "Se reemplazó la referencia habitual del vehículo " + selected.getVehicle().getPlate(),
                        previous.getDriver().getUser().getUsername(), selected.getDriver().getUser().getUsername());
            }
        }
        assignments.flush();
        selected.setHabitual(true);
        DriverVehicleAssignment saved;
        try {
            saved = assignments.saveAndFlush(selected);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La unidad ya tiene otro chofer habitual vigente", ex);
        }
        audit.registrar("FLOTA", "ASIGNACION_CHOFER_VEHICULO", saved.getId(), "SET_HABITUAL",
                "Se definió el chofer habitual del vehículo " + saved.getVehicle().getPlate(),
                null, saved.getDriver().getUser().getUsername());
        return response(saved, List.of());
    }

    public DriverVehicleAssignmentDtos.AssignmentResponse close(Long id, LocalDateTime endAt) {
        DriverVehicleAssignment assignment = assignments.findById(id)
                .orElseThrow(() -> missing("Asignación no encontrada"));
        if (assignment.getEndAt() != null)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La asignación ya se encuentra cerrada");
        LocalDateTime end = endAt == null ? LocalDateTime.now() : endAt;
        if (end.isAfter(LocalDateTime.now()))
            throw bad("La fecha de término no puede ser futura; las asignaciones se cierran al momento de finalizar");
        if (end.isBefore(assignment.getStartAt()))
            throw bad("La fecha de término no puede ser anterior a la fecha de inicio");
        assignment.setEndAt(end);
        DriverVehicleAssignment saved = assignments.save(assignment);
        audit.registrar("FLOTA", "ASIGNACION_CHOFER_VEHICULO", saved.getId(), "CLOSED",
                "Se cerró la asignación del chofer " + saved.getDriver().getUser().getUsername()
                        + " al vehículo " + saved.getVehicle().getPlate(),
                null, end.toString());
        return response(saved, List.of());
    }

    private DriverVehicleAssignmentDtos.AssignmentResponse response(
            DriverVehicleAssignment a, List<String> warnings) {
        Driver d = a.getDriver();
        String name = (d.getUser().getFirstName() + " " + d.getUser().getLastName()).trim();
        return new DriverVehicleAssignmentDtos.AssignmentResponse(a.getId(), d.getId(),
                d.getUser().getUsername(), name, a.getVehicle().getId(),
                a.getVehicle().getPlate(), a.getVehicle().getType().name(), a.getStartAt(),
                a.getEndAt(), a.getReason(), a.getObservations(), a.isHabitual(), warnings);
    }

    private ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    private ResponseStatusException missing(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
