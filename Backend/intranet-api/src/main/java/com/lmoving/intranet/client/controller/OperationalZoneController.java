package com.lmoving.intranet.client.controller;

import java.util.List;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.lmoving.intranet.client.dto.*;
import com.lmoving.intranet.client.service.OperationalZoneService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/operational-zones")
public class OperationalZoneController {
 private final OperationalZoneService service;
 public OperationalZoneController(OperationalZoneService service){this.service=service;}
 @GetMapping @PreAuthorize("hasAuthority('LOCATIONS.VIEW')") public ResponseEntity<List<OperationalZoneResponse>> list(){return ResponseEntity.ok(service.list(false));}
 @GetMapping("/admin") @PreAuthorize("hasAuthority('LOCATIONS.EDIT')") public ResponseEntity<List<OperationalZoneResponse>> listAll(){return ResponseEntity.ok(service.list(true));}
 @PostMapping @PreAuthorize("hasAuthority('LOCATIONS.CREATE')") public ResponseEntity<OperationalZoneResponse> create(@Valid @RequestBody OperationalZoneRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));}
 @PutMapping("/{id}") @PreAuthorize("hasAuthority('LOCATIONS.EDIT')") public ResponseEntity<OperationalZoneResponse> update(@PathVariable Long id,@Valid @RequestBody OperationalZoneRequest r){return ResponseEntity.ok(service.update(id,r));}
 @PatchMapping("/{id}/status") @PreAuthorize("hasAuthority('LOCATIONS.DELETE')") public ResponseEntity<OperationalZoneResponse> status(@PathVariable Long id,@Valid @RequestBody StatusRequest r){return ResponseEntity.ok(service.status(id,r.active()));}
 public record StatusRequest(@NotNull Boolean active){}
}
