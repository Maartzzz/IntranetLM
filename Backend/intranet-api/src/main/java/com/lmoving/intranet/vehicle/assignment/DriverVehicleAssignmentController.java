package com.lmoving.intranet.vehicle.assignment;

import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vehicle-driver-assignments")
public class DriverVehicleAssignmentController {
    private final DriverVehicleAssignmentService service;

    public DriverVehicleAssignmentController(DriverVehicleAssignmentService service) {
        this.service = service;
    }

    @GetMapping("/drivers")
    @PreAuthorize("hasAuthority('FLEET.VIEW')")
    public List<DriverVehicleAssignmentDtos.DriverOption> drivers() {
        return service.driverOptions();
    }

    @GetMapping("/vehicles/{vehicleId}/habitual")
    @PreAuthorize("hasAuthority('FLEET.VIEW')")
    public DriverVehicleAssignmentDtos.DriverOption habitualDriver(@PathVariable Long vehicleId) {
        return service.habitualDriver(vehicleId);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('FLEET.VIEW')")
    public List<DriverVehicleAssignmentDtos.AssignmentResponse> history(
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return service.history(activeOnly);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FLEET.EDIT')")
    public DriverVehicleAssignmentDtos.AssignmentResponse create(
            @RequestBody DriverVehicleAssignmentDtos.AssignmentRequest request) {
        return service.create(request);
    }

    @PatchMapping("/{id}/habitual")
    @PreAuthorize("hasAuthority('FLEET.EDIT')")
    public DriverVehicleAssignmentDtos.AssignmentResponse markHabitual(@PathVariable Long id) {
        return service.markHabitual(id);
    }

    @PatchMapping("/{id}/close")
    @PreAuthorize("hasAuthority('FLEET.EDIT')")
    public DriverVehicleAssignmentDtos.AssignmentResponse close(
            @PathVariable Long id, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endAt) {
        return service.close(id, endAt);
    }
}
