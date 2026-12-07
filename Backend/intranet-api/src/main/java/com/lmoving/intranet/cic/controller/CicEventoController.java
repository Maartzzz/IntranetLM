package com.lmoving.intranet.cic.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lmoving.intranet.cic.dto.CicEventoResponse;
import com.lmoving.intranet.cic.service.CicEventoService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/cic")
public class CicEventoController {

    private final CicEventoService service;

    public CicEventoController(CicEventoService service) {
        this.service = service;
    }

    @PreAuthorize("hasAuthority('CIC.EVENTS.VIEW')")
    @GetMapping("/eventos")
    public ResponseEntity<List<CicEventoResponse>> publicados() {
        return ResponseEntity.ok(service.publicados());
    }

    @PreAuthorize("hasAuthority('CIC.EVENTS.VIEW')")
    @GetMapping("/admin/eventos")
    public ResponseEntity<List<CicEventoResponse>> administracion() {
        return ResponseEntity.ok(service.administracion());
    }

    @PreAuthorize("hasAuthority('CIC.EVENTS.CREATE')")
    @PostMapping("/admin/eventos")
    public ResponseEntity<CicEventoResponse> crear(@Valid @RequestBody EventoRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(
                request.titulo(), request.descripcion(), request.fechaInicio(), request.fechaFin(),
                request.ubicacion(), request.url(), authentication.getName()));
    }

    @PreAuthorize("hasAuthority('CIC.EVENTS.EDIT')")
    @PutMapping("/admin/eventos/{id}")
    public ResponseEntity<CicEventoResponse> actualizar(@PathVariable Long id,
            @Valid @RequestBody EventoRequest request) {
        return ResponseEntity.ok(service.actualizar(id, request.titulo(), request.descripcion(),
                request.fechaInicio(), request.fechaFin(), request.ubicacion(), request.url()));
    }

    @PreAuthorize("hasAuthority('CIC.EVENTS.EDIT')")
    @PatchMapping("/admin/eventos/{id}/estado")
    public ResponseEntity<CicEventoResponse> cambiarEstado(@PathVariable Long id,
            @Valid @RequestBody EstadoEventoRequest request) {
        return ResponseEntity.ok(service.cambiarEstado(id, request.estado()));
    }

    public record EventoRequest(
            @NotBlank @Size(max = 200) String titulo,
            String descripcion,
            @NotNull LocalDateTime fechaInicio,
            @NotNull LocalDateTime fechaFin,
            @Size(max = 200) String ubicacion,
            @Size(max = 1000) String url) {
    }

    public record EstadoEventoRequest(@NotBlank String estado) {
    }
}
