package com.lmoving.intranet.client.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.lmoving.intranet.client.dto.ClientAliasDtos.*;
import com.lmoving.intranet.client.service.ClientAliasService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/clients/{clientId}/aliases")
public class ClientAliasController {
    private final ClientAliasService service;
    public ClientAliasController(ClientAliasService service) { this.service = service; }
    @GetMapping @PreAuthorize("hasAuthority('CLIENTS.VIEW')")
    public List<Response> list(@PathVariable Long clientId) { return service.list(clientId); }
    @PostMapping @PreAuthorize("hasAuthority('CLIENTS.EDIT')")
    public ResponseEntity<Response> create(@PathVariable Long clientId, @Valid @RequestBody Request request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(clientId, request));
    }
    @PatchMapping("/{aliasId}/status") @PreAuthorize("hasAuthority('CLIENTS.EDIT')")
    public Response changeStatus(@PathVariable Long clientId, @PathVariable Long aliasId, @RequestBody StatusRequest request) {
        if (request.active() == null) throw new IllegalArgumentException("Indica el estado del alias.");
        return service.changeStatus(clientId, aliasId, request.active());
    }
}
