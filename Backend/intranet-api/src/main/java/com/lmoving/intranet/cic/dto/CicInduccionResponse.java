package com.lmoving.intranet.cic.dto;

import java.time.LocalDateTime;

import com.lmoving.intranet.cic.CicInduccion;

public record CicInduccionResponse(
        Long id,
        String titulo,
        String descripcion,
        String videoUrl,
        String tipoMime,
        Long tamanoBytes,
        Integer duracionSegundos,
        String estado,
        String creadoPor,
        LocalDateTime creadoEn,
        LocalDateTime publicadoEn) {

    public static CicInduccionResponse from(CicInduccion induccion) {
        return new CicInduccionResponse(
                induccion.getId(),
                induccion.getTitulo(),
                induccion.getDescripcion(),
                "/api/cic/inducciones/" + induccion.getId() + "/video",
                induccion.getTipoMime(),
                induccion.getTamanoBytes(),
                induccion.getDuracionSegundos(),
                induccion.getEstado(),
                induccion.getCreadoPor().getUsername(),
                induccion.getCreadoEn(),
                induccion.getPublicadoEn());
    }
}
