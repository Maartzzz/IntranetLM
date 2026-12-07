package com.lmoving.intranet.rates.service;

import java.math.BigDecimal; import java.time.LocalDate; import java.util.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.lmoving.intranet.rates.entity.*; import com.lmoving.intranet.rates.repository.*;
import com.lmoving.intranet.rates.dto.*; import com.lmoving.intranet.client.*; import com.lmoving.intranet.client.repository.*; import com.lmoving.intranet.cargotype.*; import com.lmoving.intranet.cargotype.repository.*;

@Service
public class RateManagementService {
 private static final System.Logger LOGGER = System.getLogger(RateManagementService.class.getName());
 private final AdditionalServiceRepository services; private final ServiceRateRuleRepository rules; private final ClientRepository clients;
 private final OperationalZoneRepository zones; private final CargoTypeRepository cargoTypes; private final com.lmoving.intranet.rates.repository.WeightRangeRepository weightRanges; private final com.lmoving.intranet.rates.repository.VolumeRangeRepository volumeRanges;
 public RateManagementService(AdditionalServiceRepository s,ServiceRateRuleRepository r,ClientRepository c,OperationalZoneRepository z,CargoTypeRepository ct,com.lmoving.intranet.rates.repository.WeightRangeRepository wr,com.lmoving.intranet.rates.repository.VolumeRangeRepository vr){services=s;rules=r;clients=c;zones=z;cargoTypes=ct;weightRanges=wr;volumeRanges=vr;}
 @Transactional(readOnly=true) public List<AdditionalService> listServices(boolean all){return services.findAllByOrderByNameAsc().stream().filter(x->all||x.isActive()).toList();}
 @Transactional public AdditionalService saveService(Long id,AdditionalServiceRequest req){String code=req.code().trim().toUpperCase(Locale.ROOT);if(services.findAll().stream().anyMatch(x->!Objects.equals(x.getId(),id)&&x.getCode().equalsIgnoreCase(code)))throw new IllegalArgumentException("Ya existe un servicio con ese código");AdditionalService x=id==null?new AdditionalService():services.findById(id).orElseThrow(()->new IllegalArgumentException("Servicio no encontrado"));x.setCode(code);x.setName(req.name().trim());x.setDescription(req.description());x.setBillingUnit(unit(req.billingUnit()));return services.save(x);}
 @Transactional public AdditionalService serviceStatus(Long id,boolean active){AdditionalService x=services.findById(id).orElseThrow(()->new IllegalArgumentException("Servicio no encontrado"));x.setActive(active);return services.save(x);}
 @Transactional(readOnly=true) public List<ServiceRateRuleResponse> listRules(){return rules.findAllByOrderByIdDesc().stream().map(this::response).toList();}
 @Transactional public ServiceRateRuleResponse saveRule(Long id,ServiceRateRuleRequest q){String type=upper(q.rateType());if(!List.of("TRANSPORTE","ADICIONAL").contains(type))throw new IllegalArgumentException("El tipo de tarifa debe ser TRANSPORTE o ADICIONAL");if("ADICIONAL".equals(type)&&q.serviceId()==null)throw new IllegalArgumentException("Debe seleccionar un servicio adicional");if("TRANSPORTE".equals(type)&&q.serviceId()!=null)throw new IllegalArgumentException("La tarifa de transporte no debe tener un servicio adicional");if(q.effectiveTo()!=null&&q.effectiveTo().isBefore(q.effectiveFrom()))throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial");if(q.weightRangeId()!=null&&q.volumeRangeId()!=null)throw new IllegalArgumentException("Una tarifa de transporte debe utilizar peso o cubicaje, no ambos");
 if("ADICIONAL".equals(type)&&(q.weightRangeId()!=null||q.volumeRangeId()!=null))throw new IllegalArgumentException("Los servicios adicionales no utilizan rangos de peso ni cubicaje");
 if("TRANSPORTE".equals(type)&&q.weightRangeId()!=null&&q.volumeRangeId()!=null)throw new IllegalArgumentException("Seleccione un solo criterio: peso o cubicaje");
 ServiceRateRule x=id==null?new ServiceRateRule():rules.findById(id).orElseThrow(()->new IllegalArgumentException("Tarifa no encontrada"));
 x.setRateType(type);x.setService(q.serviceId()==null?null:services.findById(q.serviceId()).orElseThrow(()->new IllegalArgumentException("Servicio no encontrado")));x.setClient(refClient(q.clientId()));x.setDestinationZone(refZone(q.destinationZoneId()));x.setOriginZone(refZone(q.originZoneId()));x.setOperationType(blankNull(q.operationType()));x.setCargoType(q.cargoTypeId()==null?null:cargoTypes.findById(q.cargoTypeId()).orElseThrow(()->new IllegalArgumentException("Tipo de carga no encontrado")));x.setContainerType(null);x.setMinWeightKg(null);x.setMaxWeightKg(null);
 com.lmoving.intranet.rates.entity.WeightRange wr=q.weightRangeId()==null?null:weightRanges.findById(q.weightRangeId()).orElseThrow(()->new IllegalArgumentException("Rango de peso no encontrado"));
 if(wr!=null&&!wr.isActive())throw new IllegalArgumentException("El rango de peso seleccionado está inactivo");x.setWeightRange(wr);
 com.lmoving.intranet.rates.entity.VolumeRange vr=q.volumeRangeId()==null?null:volumeRanges.findById(q.volumeRangeId()).orElseThrow(()->new IllegalArgumentException("Rango de cubicaje no encontrado"));
 if(vr!=null&&!vr.isActive())throw new IllegalArgumentException("El rango de cubicaje seleccionado está inactivo");x.setVolumeRange(vr);x.setBillingUnit(unit(q.billingUnit()));x.setPrice(q.price().setScale(4,java.math.RoundingMode.HALF_UP));x.setCurrency(upper(q.currency()));x.setEffectiveFrom(q.effectiveFrom());x.setEffectiveTo(q.effectiveTo());x.setNotes(q.notes());
 validateNoOverlap(x,id);return response(rules.save(x));}
 @Transactional public ServiceRateRuleResponse ruleStatus(Long id,boolean active){ServiceRateRule x=rules.findById(id).orElseThrow(()->new IllegalArgumentException("Tarifa no encontrada"));x.setActive(active);return response(rules.save(x));}
 @Transactional(readOnly=true) public RateQuoteResponse quote(RateQuoteRequest q){
 String type=upper(q.rateType());
 if(!List.of("TRANSPORTE","ADICIONAL").contains(type))throw new IllegalArgumentException("Tipo de tarifa inválido");
 if("ADICIONAL".equals(type)&&q.serviceId()==null)throw new IllegalArgumentException("Debe seleccionar un servicio adicional.");
 String operation=blankNull(q.operationType());
 List<ServiceRateRule> loadedRules=rules.findAllByOrderByIdDesc();
 LOGGER.log(System.Logger.Level.INFO, "Consulta de tarifa: tipo={0}, servicioId={1}, reglasCargadas={2}", type, q.serviceId(), loadedRules.size());
 List<ServiceRateRule> candidates=new ArrayList<>();
 for (ServiceRateRule r : loadedRules) {
   Long ruleServiceId=idOrNull(r.getService());
   Long ruleClientId=idOrNull(r.getClient());
   Long ruleDestinationZoneId=idOrNull(r.getDestinationZone());
   Long ruleOriginZoneId=idOrNull(r.getOriginZone());
   Long ruleCargoTypeId=idOrNull(r.getCargoType());
   boolean activeAndType=r.isActive() && type.equals(upper(r.getRateType()));
   boolean serviceMatches=sameOptionalId(ruleServiceId,q.serviceId());
   boolean clientMatches=matchesOptionalId(ruleClientId,q.clientId());
   boolean destinationMatches=matchesOptionalId(ruleDestinationZoneId,q.destinationZoneId());
   boolean originMatches=matchesOptionalId(ruleOriginZoneId,q.originZoneId());
   boolean operationMatches=matchesOptionalText(r.getOperationType(),operation);
   boolean cargoMatches=matchesOptionalId(ruleCargoTypeId,q.cargoTypeId());
   boolean rangeMatches=matchesRange(r,q.weightKg(),q.volumeM3());
   boolean fromDateMatches=r.getEffectiveFrom()!=null && !r.getEffectiveFrom().isAfter(q.serviceDate());
   boolean toDateMatches=r.getEffectiveTo()==null || !r.getEffectiveTo().isBefore(q.serviceDate());
   LOGGER.log(System.Logger.Level.INFO,
     "Regla tarifa ID={0}: tipo={1}, activa={2}, servicioId={3}, clienteId={4}, zonaDestinoId={5}, zonaOrigenId={6}, operacion={7}, tipoCargaId={8}, pesoRangoId={9}, volumenRangoId={10}, desde={11}, hasta={12}; filtros=[tipo/activa:{13}, servicio:{14}, cliente:{15}, zonaDestino:{16}, zonaOrigen:{17}, operacion:{18}, tipoCarga:{19}, rango:{20}, fechaDesde:{21}, fechaHasta:{22}]",
     r.getId(),r.getRateType(),r.isActive(),ruleServiceId,ruleClientId,ruleDestinationZoneId,ruleOriginZoneId,r.getOperationType(),ruleCargoTypeId,
     idOrNull(r.getWeightRange()),idOrNull(r.getVolumeRange()),r.getEffectiveFrom(),r.getEffectiveTo(),activeAndType,serviceMatches,clientMatches,
     destinationMatches,originMatches,operationMatches,cargoMatches,rangeMatches,fromDateMatches,toDateMatches);
   if(activeAndType && serviceMatches && clientMatches && destinationMatches && originMatches && operationMatches && cargoMatches && rangeMatches && fromDateMatches && toDateMatches) candidates.add(r);
 }
 LOGGER.log(System.Logger.Level.INFO, "Consulta de tarifa: reglasCoincidentes={0}", candidates.size());
 if(candidates.isEmpty())return new RateQuoteResponse(null,type,null,null,null,null,null,null,q.serviceDate(),null,"No existe una tarifa vigente para las condiciones indicadas.");
 List<ServiceRateRule> ordered=new ArrayList<>(candidates);
 ordered.sort(Comparator.comparingInt(this::specificity).reversed().thenComparing((ServiceRateRule r)->r.getEffectiveFrom(),Comparator.reverseOrder()));
 ServiceRateRule best=ordered.get(0);
 if(ordered.size()>1 && specificity(ordered.get(1))==specificity(best) && ordered.get(1).getEffectiveFrom().equals(best.getEffectiveFrom()))
   throw new IllegalArgumentException("La consulta coincide con más de una tarifa igualmente específica. Revise las reglas superpuestas.");
 return new RateQuoteResponse(best.getId(),type,best.getService()==null?null:best.getService().getName(),best.getClient()==null?null:best.getClient().getBusinessName(),best.getDestinationZone()==null?null:best.getDestinationZone().getName(),best.getBillingUnit(),best.getPrice(),best.getCurrency(),q.serviceDate(),matchLevel(best),"Tarifa encontrada.");
 }
 private boolean sameOptionalId(Long ruleValue, Long requestedValue){return Objects.equals(ruleValue,requestedValue);}
 private boolean matchesOptionalId(Long ruleValue, Long requestedValue){return ruleValue==null || Objects.equals(ruleValue,requestedValue);}
 private boolean matchesOptionalText(String ruleValue, String requestedValue){return ruleValue==null || Objects.equals(ruleValue,requestedValue);}
 private boolean matchesRange(ServiceRateRule r, BigDecimal weight, BigDecimal volume){
   if(r.getWeightRange()==null && r.getVolumeRange()==null)return true;
   if(r.getWeightRange()!=null){
     if(weight==null || weight.compareTo(r.getWeightRange().getMinValue())<0)return false;
     return r.getWeightRange().getMaxValue()==null || weight.compareTo(r.getWeightRange().getMaxValue())<=0;
   }
   if(volume==null || volume.compareTo(r.getVolumeRange().getMinValue())<0)return false;
   return r.getVolumeRange().getMaxValue()==null || volume.compareTo(r.getVolumeRange().getMaxValue())<=0;
 }
 private int specificity(ServiceRateRule r){int s=0;if(r.getClient()!=null)s+=100;if(r.getDestinationZone()!=null)s+=40;if(r.getOriginZone()!=null)s+=20;if(r.getOperationType()!=null)s+=10;if(r.getCargoType()!=null)s+=8;if(r.getWeightRange()!=null||r.getVolumeRange()!=null)s+=2;return s;}
 private String matchLevel(ServiceRateRule r){if(r.getClient()!=null&&r.getDestinationZone()!=null)return "CLIENTE_ZONA";if(r.getClient()!=null)return "CLIENTE";if(r.getDestinationZone()!=null)return "GENERAL_ZONA";return "GENERAL";}
 private void validateNoOverlap(ServiceRateRule x,Long id){for(ServiceRateRule y:rules.findAll()){if(Objects.equals(y.getId(),id)||!y.isActive()||!sameDimensions(x,y))continue;LocalDate xe=x.getEffectiveTo()==null?LocalDate.MAX:x.getEffectiveTo(),ye=y.getEffectiveTo()==null?LocalDate.MAX:y.getEffectiveTo();if(!x.getEffectiveFrom().isAfter(ye)&&!y.getEffectiveFrom().isAfter(xe))throw new IllegalArgumentException("Ya existe una tarifa activa con las mismas condiciones y fechas superpuestas (ID "+y.getId()+")");}}
 private boolean sameDimensions(ServiceRateRule a,ServiceRateRule b){return Objects.equals(a.getRateType(),b.getRateType())&&id(a.getService())==id(b.getService())&&id(a.getClient())==id(b.getClient())&&id(a.getDestinationZone())==id(b.getDestinationZone())&&id(a.getOriginZone())==id(b.getOriginZone())&&Objects.equals(a.getOperationType(),b.getOperationType())&&id(a.getCargoType())==id(b.getCargoType())&&id(a.getWeightRange())==id(b.getWeightRange())&&id(a.getVolumeRange())==id(b.getVolumeRange());}
 private long id(Object o){if(o==null)return 0;if(o instanceof AdditionalService x)return x.getId();if(o instanceof Client x)return x.getId();if(o instanceof OperationalZone x)return x.getId();if(o instanceof CargoType x)return x.getId();if(o instanceof com.lmoving.intranet.rates.entity.WeightRange x)return x.getId();if(o instanceof com.lmoving.intranet.rates.entity.VolumeRange x)return x.getId();return -1;}
 private Client refClient(Long id){return id==null?null:clients.findById(id).orElseThrow(()->new IllegalArgumentException("Cliente no encontrado"));}private OperationalZone refZone(Long id){return id==null?null:zones.findById(id).orElseThrow(()->new IllegalArgumentException("Zona no encontrada"));}
 private ServiceRateRuleResponse response(ServiceRateRule r){return new ServiceRateRuleResponse(r.getId(),r.getRateType(),idOrNull(r.getService()),r.getService()==null?null:r.getService().getName(),idOrNull(r.getClient()),r.getClient()==null?null:r.getClient().getBusinessName(),idOrNull(r.getDestinationZone()),r.getDestinationZone()==null?null:r.getDestinationZone().getName(),idOrNull(r.getOriginZone()),r.getOriginZone()==null?null:r.getOriginZone().getName(),r.getOperationType(),idOrNull(r.getCargoType()),r.getCargoType()==null?null:r.getCargoType().getName(),idOrNull(r.getWeightRange()),r.getWeightRange()==null?null:r.getWeightRange().getCode(),r.getWeightRange()==null?null:r.getWeightRange().getMinValue(),r.getWeightRange()==null?null:r.getWeightRange().getMaxValue(),idOrNull(r.getVolumeRange()),r.getVolumeRange()==null?null:r.getVolumeRange().getCode(),r.getVolumeRange()==null?null:r.getVolumeRange().getMinValue(),r.getVolumeRange()==null?null:r.getVolumeRange().getMaxValue(),r.getBillingUnit(),r.getPrice(),r.getCurrency(),r.getEffectiveFrom(),r.getEffectiveTo(),r.isActive(),r.getNotes());}
 private Long idOrNull(Object o){return o==null?null:id(o);}private String unit(String v){String x=upper(v);if(!List.of("SERVICIO","VIAJE","HORA","TONELADA","CONTENEDOR","DIA","KM").contains(x))throw new IllegalArgumentException("Unidad de cobro no válida");return x;}private String upper(String s){return s==null?"":s.trim().toUpperCase(Locale.ROOT);}private String blankNull(String s){return s==null||s.isBlank()?null:s.trim().toUpperCase(Locale.ROOT);}
}
