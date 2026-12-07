package com.lmoving.intranet.cic.dto;

import java.time.LocalDateTime;

import com.lmoving.intranet.cic.CicInduccionRegistro;

public record CicInduccionMiRegistroResponse(
        Long induccionId,
        LocalDateTime revisadaEn,
        LocalDateTime vistaEn,
        Integer segundosVisualizados,
        Integer duracionSegundos,
        boolean revisada,
        boolean vista) {

    public static CicInduccionMiRegistroResponse from(CicInduccionRegistro registro) {
        return new CicInduccionMiRegistroResponse(
                registro.getInduccion().getId(),
                registro.getRevisadaEn(),
                registro.getVistaEn(),
                registro.getSegundosVisualizados(),
                registro.getDuracionSegundos(),
                registro.getRevisadaEn() != null,
                registro.getVistaEn() != null);
    }
}
