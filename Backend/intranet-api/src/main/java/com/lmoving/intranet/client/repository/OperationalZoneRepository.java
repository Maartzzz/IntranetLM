package com.lmoving.intranet.client.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.lmoving.intranet.client.OperationalZone;
public interface OperationalZoneRepository extends JpaRepository<OperationalZone,Long> {
 List<OperationalZone> findAllByOrderByNameAsc();
 List<OperationalZone> findAllByActiveTrueOrderByNameAsc();
 boolean existsByCodeIgnoreCase(String code);
 boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
