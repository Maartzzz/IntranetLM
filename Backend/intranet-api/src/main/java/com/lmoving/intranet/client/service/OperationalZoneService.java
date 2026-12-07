package com.lmoving.intranet.client.service;

import java.util.List;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.lmoving.intranet.client.OperationalZone;
import com.lmoving.intranet.client.dto.*;
import com.lmoving.intranet.client.repository.OperationalZoneRepository;
import com.lmoving.intranet.client.repository.LocationZoneAssignmentRepository;

@Service
public class OperationalZoneService {
 private final OperationalZoneRepository repository; private final LocationZoneAssignmentRepository assignments;
 public OperationalZoneService(OperationalZoneRepository repository,LocationZoneAssignmentRepository assignments){this.repository=repository;this.assignments=assignments;}
 @Transactional(readOnly=true) public List<OperationalZoneResponse> list(boolean all){return (all?repository.findAllByOrderByNameAsc():repository.findAllByActiveTrueOrderByNameAsc()).stream().map(OperationalZoneResponse::from).toList();}
 @Transactional public OperationalZoneResponse create(OperationalZoneRequest r){
  String code=r.code().trim().toUpperCase();
  if(repository.existsByCodeIgnoreCase(code)) throw conflict("Ya existe una zona con ese código");
  OperationalZone z=new OperationalZone(); apply(z,r,code); z.setActive(true); return OperationalZoneResponse.from(repository.save(z));
 }
 @Transactional public OperationalZoneResponse update(Long id,OperationalZoneRequest r){
  OperationalZone z=find(id); String code=r.code().trim().toUpperCase();
  if(repository.existsByCodeIgnoreCaseAndIdNot(code,id)) throw conflict("Ya existe otra zona con ese código");
  apply(z,r,code); return OperationalZoneResponse.from(repository.save(z));
 }
 @Transactional public OperationalZoneResponse status(Long id,boolean active){
  OperationalZone z=find(id);
  if(!active && assignments.existsByZone_IdAndEndAtIsNull(id)) throw conflict("No se puede desactivar una zona que está asignada actualmente a una ubicación");
  z.setActive(active); return OperationalZoneResponse.from(repository.save(z));
 }
 private OperationalZone find(Long id){return repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"No se encontró la zona"));}
 private void apply(OperationalZone z,OperationalZoneRequest r,String code){z.setCode(code);z.setName(r.name().trim());z.setDescription(clean(r.description()));}
 private String clean(String s){return s==null||s.isBlank()?null:s.trim();}
 private ResponseStatusException conflict(String s){return new ResponseStatusException(HttpStatus.CONFLICT,s);}
}
