package com.lmoving.intranet.rates.service;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.lmoving.intranet.rates.dto.RateRangeRequest;
import com.lmoving.intranet.rates.entity.*;
import com.lmoving.intranet.rates.repository.*;

@Service
public class RateRangeCatalogService {
 private final WeightRangeRepository weights; private final VolumeRangeRepository volumes; private final ServiceRateRuleRepository rules;
 public RateRangeCatalogService(WeightRangeRepository w,VolumeRangeRepository v,ServiceRateRuleRepository r){weights=w;volumes=v;rules=r;}
 @Transactional(readOnly=true) public List<WeightRange> weights(boolean all){return weights.findAllByOrderByMinValueAsc().stream().filter(x->all||x.isActive()).toList();}
 @Transactional(readOnly=true) public List<VolumeRange> volumes(boolean all){return volumes.findAllByOrderByMinValueAsc().stream().filter(x->all||x.isActive()).toList();}
 @Transactional public WeightRange saveWeight(Long id,RateRangeRequest q){WeightRange x=id==null?new WeightRange():weights.findById(id).orElseThrow(()->new IllegalArgumentException("Rango de peso no encontrado"));
 if(id!=null&&rules.findAll().stream().anyMatch(r->r.getWeightRange()!=null&&r.getWeightRange().getId().equals(id)))throw new IllegalArgumentException("Este rango ya está asociado a tarifas. Cree un nuevo rango para no modificar reglas existentes.");
 validate(q.minValue(),q.maxValue(),weights.findAll().stream().filter(y->!Objects.equals(y.getId(),id)&&y.isActive()).map(y->new BigDecimal[]{y.getMinValue(),y.getMaxValue()}).toList()); x.setCode(code(q.code()));x.setMinValue(q.minValue());x.setMaxValue(q.maxValue());return weights.save(x);}
 @Transactional public VolumeRange saveVolume(Long id,RateRangeRequest q){VolumeRange x=id==null?new VolumeRange():volumes.findById(id).orElseThrow(()->new IllegalArgumentException("Rango de cubicaje no encontrado"));
 if(id!=null&&rules.findAll().stream().anyMatch(r->r.getVolumeRange()!=null&&r.getVolumeRange().getId().equals(id)))throw new IllegalArgumentException("Este rango ya está asociado a tarifas. Cree un nuevo rango para no modificar reglas existentes.");
 validate(q.minValue(),q.maxValue(),volumes.findAll().stream().filter(y->!Objects.equals(y.getId(),id)&&y.isActive()).map(y->new BigDecimal[]{y.getMinValue(),y.getMaxValue()}).toList()); x.setCode(code(q.code()));x.setMinValue(q.minValue());x.setMaxValue(q.maxValue());return volumes.save(x);}
 @Transactional public WeightRange weightStatus(Long id,boolean active){WeightRange x=weights.findById(id).orElseThrow();if(!active&&rulesWeightInUse(id))throw new IllegalArgumentException("El rango está utilizado por tarifas activas");x.setActive(active);return weights.save(x);}
 @Transactional public VolumeRange volumeStatus(Long id,boolean active){VolumeRange x=volumes.findById(id).orElseThrow();if(!active&&rulesVolumeInUse(id))throw new IllegalArgumentException("El rango está utilizado por tarifas activas");x.setActive(active);return volumes.save(x);}
 private boolean rulesWeightInUse(Long id){return false;}
 private boolean rulesVolumeInUse(Long id){return false;}
 private void validate(BigDecimal min,BigDecimal max,List<BigDecimal[]> ranges){if(max!=null&&max.compareTo(min)<0)throw new IllegalArgumentException("El límite máximo no puede ser menor al mínimo");for(BigDecimal[] r:ranges){BigDecimal oldMax=r[1];if((max==null||r[0].compareTo(max)<=0)&&(oldMax==null||min.compareTo(oldMax)<=0))throw new IllegalArgumentException("El rango se superpone con otro rango activo");}}
 private String code(String s){return s.trim().toUpperCase(Locale.ROOT);}
}
