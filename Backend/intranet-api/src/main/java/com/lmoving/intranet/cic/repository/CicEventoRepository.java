package com.lmoving.intranet.cic.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lmoving.intranet.cic.CicEvento;

public interface CicEventoRepository extends JpaRepository<CicEvento, Long> {
    List<CicEvento> findByEstadoOrderByFechaInicioAsc(String estado);
    List<CicEvento> findAllByOrderByFechaInicioAsc();
}
