package com.lmoving.intranet.cic.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lmoving.intranet.cic.CicInduccionRegistro;

public interface CicInduccionRegistroRepository extends JpaRepository<CicInduccionRegistro, Long> {
    Optional<CicInduccionRegistro> findByInduccionIdAndUsuarioUsername(Long induccionId, String username);
    List<CicInduccionRegistro> findAllByInduccionId(Long induccionId);
}
