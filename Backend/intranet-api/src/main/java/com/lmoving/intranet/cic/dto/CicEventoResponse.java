package com.lmoving.intranet.cic.dto;

import java.time.LocalDateTime;

import com.lmoving.intranet.cic.CicEvento;

public record CicEventoResponse(
        Long id,
        String titulo,
        String descripcion,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin,
        String ubicacion,
        String url,
        String estado,
        String creadoPor,
        LocalDateTime creadoEn,
        LocalDateTime publicadoEn) {

    public static CicEventoResponse from(CicEvento evento) {
        return new CicEventoResponse(
                evento.getId(),
                evento.getTitulo(),
                evento.getDescripcion(),
                evento.getFechaInicio(),
                evento.getFechaFin(),
                evento.getUbicacion(),
                evento.getUrl(),
                evento.getEstado(),
                evento.getCreadoPor().getUsername(),
                evento.getCreadoEn(),
                evento.getPublicadoEn());
    }
}
