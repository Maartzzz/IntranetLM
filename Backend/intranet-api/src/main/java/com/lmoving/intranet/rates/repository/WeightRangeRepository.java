package com.lmoving.intranet.rates.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.lmoving.intranet.rates.entity.WeightRange;
public interface WeightRangeRepository extends JpaRepository<WeightRange,Long> {
  List<WeightRange> findAllByOrderByMinValueAsc();
}
