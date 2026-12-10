package com.lmoving.intranet.cic.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lmoving.intranet.cic.CicInduccion;

public interface CicInduccionRepository extends JpaRepository<CicInduccion, Long> {
    List<CicInduccion> findByEstadoOrderByPublicadoEnDesc(String estado);
    List<CicInduccion> findAllByOrderByCreadoEnDesc();
}
