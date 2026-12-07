package com.lmoving.intranet.client.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.lmoving.intranet.client.*;
import com.lmoving.intranet.client.dto.*;
import com.lmoving.intranet.client.repository.*;

@Service
public class LocationZoneAssignmentService {
 private final LocationRepository locations; private final OperationalZoneRepository zones; private final LocationZoneAssignmentRepository assignments;
 public LocationZoneAssignmentService(LocationRepository locations,OperationalZoneRepository zones,LocationZoneAssignmentRepository assignments){this.locations=locations;this.zones=zones;this.assignments=assignments;}
 @Transactional(readOnly=true) public List<LocationZoneAssignmentResponse> history(Long locationId){ensureLocation(locationId);return assignments.findAllByLocation_IdOrderByStartAtDesc(locationId).stream().map(LocationZoneAssignmentResponse::from).toList();}
 @Transactional(readOnly=true) public LocationZoneAssignmentResponse current(Long locationId){return assignments.findByLocation_IdAndEndAtIsNull(locationId).map(LocationZoneAssignmentResponse::from).orElse(null);}
 @Transactional public LocationZoneAssignmentResponse assign(Long locationId,LocationZoneAssignmentRequest r){
  Location location=ensureLocation(locationId);
  OperationalZone zone=zones.findById(r.zoneId()).filter(OperationalZone::isActive).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"La zona no existe o está inactiva"));
  if(r.startAt().isAfter(LocalDateTime.now())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La fecha de inicio no puede estar en el futuro");
  var latest=assignments.findFirstByLocation_IdOrderByStartAtDesc(locationId).orElse(null);
  var current=assignments.findByLocation_IdAndEndAtIsNull(locationId).orElse(null);
  if(current!=null && current.getZone().getId().equals(zone.getId())) throw new ResponseStatusException(HttpStatus.CONFLICT,"La ubicación ya tiene asignada esa zona");
  if(latest!=null && !r.startAt().isAfter(latest.getStartAt())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La fecha debe ser posterior a la última asignación registrada");
  if(latest!=null && latest.getEndAt()!=null && r.startAt().isBefore(latest.getEndAt())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La fecha se superpone con una asignación histórica");
  if(current!=null){ current.setEndAt(r.startAt()); assignments.saveAndFlush(current); }
  LocationZoneAssignment a=new LocationZoneAssignment();a.setLocation(location);a.setZone(zone);a.setStartAt(r.startAt());a.setReason(clean(r.reason())); Authentication auth=SecurityContextHolder.getContext().getAuthentication(); if(auth!=null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) a.setCreatedBy(auth.getName());
  return LocationZoneAssignmentResponse.from(assignments.save(a));
 }
 private Location ensureLocation(Long id){return locations.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"No se encontró la ubicación"));}
 private String clean(String s){return s==null||s.isBlank()?null:s.trim();}
}
