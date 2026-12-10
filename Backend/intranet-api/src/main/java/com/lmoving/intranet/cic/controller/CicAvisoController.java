package com.lmoving.intranet.cic.controller;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.lmoving.intranet.cic.dto.CicAvisoResponse;
import com.lmoving.intranet.cic.service.CicAvisoService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
@RestController
@RequestMapping("/api/cic")
public class CicAvisoController {
 private final CicAvisoService service;
 public CicAvisoController(CicAvisoService service){this.service=service;}
 @PreAuthorize("hasAuthority('CIC.NEWS.VIEW')") @GetMapping("/avisos")
 public ResponseEntity<List<CicAvisoResponse>> publicados(){return ResponseEntity.ok(service.publicados());}
 @PreAuthorize("hasAuthority('CIC.NEWS.VIEW')") @GetMapping("/admin/avisos")
 public ResponseEntity<List<CicAvisoResponse>> admin(){return ResponseEntity.ok(service.admin());}
 @PreAuthorize("hasAuthority('CIC.NEWS.CREATE')") @PostMapping("/admin/avisos")
 public ResponseEntity<CicAvisoResponse> crear(@Valid @RequestBody CrearAvisoRequest r,Authentication auth){
  return ResponseEntity.ok(service.crear(r.titulo(),r.resumen(),r.contenido(),r.prioridad(),r.vigenteDesde(),r.vigenteHasta(),auth.getName()));
 }
 @PreAuthorize("hasAuthority('CIC.NEWS.CREATE')")
 @PostMapping(value="/admin/avisos/imagen", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 public ResponseEntity<CicAvisoResponse> crearSoloImagen(
  @RequestPart("imagen") MultipartFile imagen,
  @RequestParam(value="vigenteDesde",required=false) LocalDateTime vigenteDesde,
  @RequestParam(value="vigenteHasta",required=false) LocalDateTime vigenteHasta,
  Authentication auth){
  return ResponseEntity.ok(service.crearSoloImagen(imagen,vigenteDesde,vigenteHasta,auth.getName()));
 }
 @PreAuthorize("hasAuthority('CIC.NEWS.VIEW')")
 @GetMapping(value="/avisos/{id}/imagen")
 public ResponseEntity<Resource> imagen(@PathVariable Long id){
  Resource imagen=service.imagenPublicada(id);
  MediaType tipo=MediaType.parseMediaType(service.mimeImagenPublicada(id));
  return ResponseEntity.ok().contentType(tipo).body(imagen);
 }
 @PreAuthorize("hasAuthority('CIC.NEWS.EDIT')") @PatchMapping("/admin/avisos/{id}/estado")
 public ResponseEntity<CicAvisoResponse> estado(@PathVariable Long id,@Valid @RequestBody EstadoRequest r){return ResponseEntity.ok(service.estado(id,r.estado()));}
 public record CrearAvisoRequest(@NotBlank String titulo,String resumen,@NotBlank String contenido,@NotBlank String prioridad,LocalDateTime vigenteDesde,LocalDateTime vigenteHasta){}
 public record EstadoRequest(@NotBlank String estado){}
}
