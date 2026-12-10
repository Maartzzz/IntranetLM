package com.lmoving.intranet.client.controller;

import java.util.List;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.lmoving.intranet.client.dto.*;
import com.lmoving.intranet.client.service.LocationZoneAssignmentService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/locations/{locationId}/zone")
public class LocationZoneAssignmentController {
 private final LocationZoneAssignmentService service;
 public LocationZoneAssignmentController(LocationZoneAssignmentService service){this.service=service;}
 @GetMapping @PreAuthorize("hasAuthority('LOCATIONS.VIEW')") public ResponseEntity<LocationZoneAssignmentResponse> current(@PathVariable Long locationId){return ResponseEntity.ok(service.current(locationId));}
 @GetMapping("/history") @PreAuthorize("hasAuthority('LOCATIONS.VIEW')") public ResponseEntity<List<LocationZoneAssignmentResponse>> history(@PathVariable Long locationId){return ResponseEntity.ok(service.history(locationId));}
 @PostMapping @PreAuthorize("hasAuthority('LOCATIONS.EDIT')") public ResponseEntity<LocationZoneAssignmentResponse> assign(@PathVariable Long locationId,@Valid @RequestBody LocationZoneAssignmentRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.assign(locationId,r));}
}
