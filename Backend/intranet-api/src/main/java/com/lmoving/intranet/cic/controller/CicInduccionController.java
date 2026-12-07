package com.lmoving.intranet.cic.controller;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.lmoving.intranet.cic.dto.CicInduccionMiRegistroResponse;
import com.lmoving.intranet.cic.dto.CicInduccionReporteResponse;
import com.lmoving.intranet.cic.dto.CicInduccionResponse;
import com.lmoving.intranet.cic.service.CicInduccionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/cic")
public class CicInduccionController {

    private final CicInduccionService service;

    public CicInduccionController(CicInduccionService service) {
        this.service = service;
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.VIEW')")
    @GetMapping("/inducciones")
    public ResponseEntity<List<CicInduccionResponse>> publicados() {
        return ResponseEntity.ok(service.publicados());
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.VIEW')")
    @GetMapping("/admin/inducciones")
    public ResponseEntity<List<CicInduccionResponse>> administracion() {
        return ResponseEntity.ok(service.administracion());
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.CREATE')")
    @PostMapping(value = "/admin/inducciones", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CicInduccionResponse> crear(
            @RequestParam("titulo") String titulo,
            @RequestParam(value = "descripcion", required = false) String descripcion,
            @RequestParam("archivo") MultipartFile archivo,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.crear(titulo, descripcion, archivo, authentication.getName()));
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.EDIT')")
    @PutMapping("/admin/inducciones/{id}")
    public ResponseEntity<CicInduccionResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody InduccionRequest request) {
        return ResponseEntity.ok(service.actualizar(id, request.titulo(), request.descripcion()));
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.EDIT')")
    @PatchMapping("/admin/inducciones/{id}/estado")
    public ResponseEntity<CicInduccionResponse> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoRequest request) {
        return ResponseEntity.ok(service.cambiarEstado(id, request.estado()));
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.VIEW')")
    @GetMapping("/inducciones/{id}/video")
    public ResponseEntity<Resource> video(@PathVariable Long id) {
        Resource resource = service.obtenerVideoPublicado(id);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentType(mediaType)
                .body(resource);
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.VIEW')")
    @GetMapping("/inducciones/{id}/mi-registro")
    public ResponseEntity<CicInduccionMiRegistroResponse> miRegistro(
            @PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(service.miRegistro(id, authentication.getName()));
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.VIEW')")
    @PostMapping("/inducciones/{id}/revisada")
    public ResponseEntity<CicInduccionMiRegistroResponse> marcarRevisada(
            @PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(service.marcarRevisada(id, authentication.getName()));
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.VIEW')")
    @PutMapping("/inducciones/{id}/progreso")
    public ResponseEntity<CicInduccionMiRegistroResponse> actualizarProgreso(
            @PathVariable Long id,
            @Valid @RequestBody ProgresoRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(service.actualizarProgreso(
                id, authentication.getName(), request.duracionSegundos(), request.segundosVisualizados()));
    }

    @PreAuthorize("hasAuthority('CIC.INDUCTIONS.EDIT')")
    @GetMapping("/admin/inducciones/{id}/reporte")
    public ResponseEntity<List<CicInduccionReporteResponse>> reporte(@PathVariable Long id) {
        return ResponseEntity.ok(service.reporte(id));
    }

    public record InduccionRequest(
            @NotBlank @Size(max = 200) String titulo,
            @Size(max = 5000) String descripcion) {
    }

    public record EstadoRequest(@NotBlank String estado) {
    }

    public record ProgresoRequest(
            @NotNull @Positive Integer duracionSegundos,
            @NotNull @PositiveOrZero Integer segundosVisualizados) {
    }
}
