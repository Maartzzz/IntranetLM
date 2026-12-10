package com.lmoving.intranet.rates.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.lmoving.intranet.rates.entity.VolumeRange;
public interface VolumeRangeRepository extends JpaRepository<VolumeRange,Long> {
  List<VolumeRange> findAllByOrderByMinValueAsc();
}
