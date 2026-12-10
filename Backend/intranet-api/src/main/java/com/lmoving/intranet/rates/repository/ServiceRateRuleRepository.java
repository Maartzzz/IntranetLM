package com.lmoving.intranet.rates.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.lmoving.intranet.rates.entity.ServiceRateRule;

public interface ServiceRateRuleRepository extends JpaRepository<ServiceRateRule, Long> {
    List<ServiceRateRule> findAllByOrderByIdDesc();
}
