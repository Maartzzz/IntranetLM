package com.lmoving.intranet.cic.dto;

import java.time.LocalDateTime;

public record CicInduccionReporteResponse(
        Long induccionId,
        String username,
        String nombreCompleto,
        LocalDateTime revisadaEn,
        LocalDateTime vistaEn,
        Integer segundosVisualizados,
        Integer duracionSegundos,
        boolean revisada,
        boolean vista) {
}
