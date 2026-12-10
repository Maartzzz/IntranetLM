package com.lmoving.intranet.cic.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.lmoving.intranet.cic.CicAviso;
public interface CicAvisoRepository extends JpaRepository<CicAviso,Long> {
 List<CicAviso> findByEstadoOrderByPublicadoEnDesc(String estado);
 List<CicAviso> findAllByOrderByCreadoEnDesc();
}
