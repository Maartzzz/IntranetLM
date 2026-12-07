package com.lmoving.intranet.cic.dto;

import java.time.LocalDateTime;
import com.lmoving.intranet.cic.CicAviso;

public record CicAvisoResponse(
 Long id, String titulo, String resumen, String contenido, String prioridad,
 String estado, LocalDateTime vigenteDesde, LocalDateTime vigenteHasta, String creadoPor,
 LocalDateTime creadoEn, LocalDateTime actualizadoEn, LocalDateTime publicadoEn,
 String imagenUrl
) {
 public static CicAvisoResponse from(CicAviso a) {
  String imagenUrl = a.getImagenArchivo() == null ? null : "/api/cic/avisos/" + a.getId() + "/imagen";
  return new CicAvisoResponse(a.getId(), a.getTitulo(), a.getResumen(), a.getContenido(),
   a.getPrioridad(), a.getEstado(), a.getVigenteDesde(), a.getVigenteHasta(),
   a.getCreadoPor().getUsername(), a.getCreadoEn(), a.getActualizadoEn(),
   a.getPublicadoEn(), imagenUrl);
 }
}
