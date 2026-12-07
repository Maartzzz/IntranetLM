package com.lmoving.intranet.rates.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.lmoving.intranet.rates.entity.AdditionalService;
public interface AdditionalServiceRepository extends JpaRepository<AdditionalService,Long>{
 List<AdditionalService> findAllByOrderByNameAsc(); boolean existsByCodeIgnoreCase(String code);
}
