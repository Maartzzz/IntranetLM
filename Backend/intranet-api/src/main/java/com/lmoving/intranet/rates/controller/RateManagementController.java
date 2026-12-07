package com.lmoving.intranet.rates.controller;
import java.util.List; import org.springframework.http.*; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*;
import com.lmoving.intranet.rates.entity.AdditionalService; import com.lmoving.intranet.rates.service.RateManagementService; import com.lmoving.intranet.rates.dto.*; import jakarta.validation.Valid; import jakarta.validation.constraints.NotNull;
@RestController @RequestMapping("/api/rates")
public class RateManagementController {
 private final RateManagementService service; private final com.lmoving.intranet.rates.service.RateRangeCatalogService ranges;
 public RateManagementController(RateManagementService s,com.lmoving.intranet.rates.service.RateRangeCatalogService r){service=s;ranges=r;}
 @GetMapping("/additional-services") @PreAuthorize("hasAuthority('RATES.VIEW')") public List<AdditionalService> services(){return service.listServices(false);}
 @GetMapping("/additional-services/admin") @PreAuthorize("hasAuthority('RATES.MANAGE')") public List<AdditionalService> allServices(){return service.listServices(true);}
 @PostMapping("/additional-services") @PreAuthorize("hasAuthority('RATES.MANAGE')") public ResponseEntity<AdditionalService> createService(@Valid @RequestBody AdditionalServiceRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.saveService(null,r));}
 @PutMapping("/additional-services/{id}") @PreAuthorize("hasAuthority('RATES.MANAGE')") public AdditionalService updateService(@PathVariable Long id,@Valid @RequestBody AdditionalServiceRequest r){return service.saveService(id,r);}
 @PatchMapping("/additional-services/{id}/status") @PreAuthorize("hasAuthority('RATES.MANAGE')") public AdditionalService serviceStatus(@PathVariable Long id,@Valid @RequestBody StatusRequest r){return service.serviceStatus(id,r.active());}
 @GetMapping("/rules") @PreAuthorize("hasAuthority('RATES.MANAGE')") public List<ServiceRateRuleResponse> rules(){return service.listRules();}
 @PostMapping("/rules") @PreAuthorize("hasAuthority('RATES.MANAGE')") public ResponseEntity<ServiceRateRuleResponse> createRule(@Valid @RequestBody ServiceRateRuleRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.saveRule(null,r));}
 @PutMapping("/rules/{id}") @PreAuthorize("hasAuthority('RATES.MANAGE')") public ServiceRateRuleResponse updateRule(@PathVariable Long id,@Valid @RequestBody ServiceRateRuleRequest r){return service.saveRule(id,r);}
 @PatchMapping("/rules/{id}/status") @PreAuthorize("hasAuthority('RATES.MANAGE')") public ServiceRateRuleResponse ruleStatus(@PathVariable Long id,@Valid @RequestBody StatusRequest r){return service.ruleStatus(id,r.active());}
 @PostMapping("/quote") @PreAuthorize("hasAuthority('RATES.VIEW')") public RateQuoteResponse quote(@Valid @RequestBody RateQuoteRequest r){return service.quote(r);}

 @GetMapping("/ranges/weight") @PreAuthorize("hasAuthority('RATES.MANAGE')") public List<com.lmoving.intranet.rates.entity.WeightRange> weightRanges(){return ranges.weights(true);}
 @PostMapping("/ranges/weight") @PreAuthorize("hasAuthority('RATES.MANAGE')") public com.lmoving.intranet.rates.entity.WeightRange createWeightRange(@Valid @RequestBody RateRangeRequest r){return ranges.saveWeight(null,r);}
 @PutMapping("/ranges/weight/{id}") @PreAuthorize("hasAuthority('RATES.MANAGE')") public com.lmoving.intranet.rates.entity.WeightRange updateWeightRange(@PathVariable Long id,@Valid @RequestBody RateRangeRequest r){return ranges.saveWeight(id,r);}
 @PatchMapping("/ranges/weight/{id}/status") @PreAuthorize("hasAuthority('RATES.MANAGE')") public com.lmoving.intranet.rates.entity.WeightRange weightStatus(@PathVariable Long id,@Valid @RequestBody StatusRequest r){return ranges.weightStatus(id,r.active());}
 @GetMapping("/ranges/volume") @PreAuthorize("hasAuthority('RATES.MANAGE')") public List<com.lmoving.intranet.rates.entity.VolumeRange> volumeRanges(){return ranges.volumes(true);}
 @PostMapping("/ranges/volume") @PreAuthorize("hasAuthority('RATES.MANAGE')") public com.lmoving.intranet.rates.entity.VolumeRange createVolumeRange(@Valid @RequestBody RateRangeRequest r){return ranges.saveVolume(null,r);}
 @PutMapping("/ranges/volume/{id}") @PreAuthorize("hasAuthority('RATES.MANAGE')") public com.lmoving.intranet.rates.entity.VolumeRange updateVolumeRange(@PathVariable Long id,@Valid @RequestBody RateRangeRequest r){return ranges.saveVolume(id,r);}
 @PatchMapping("/ranges/volume/{id}/status") @PreAuthorize("hasAuthority('RATES.MANAGE')") public com.lmoving.intranet.rates.entity.VolumeRange volumeStatus(@PathVariable Long id,@Valid @RequestBody StatusRequest r){return ranges.volumeStatus(id,r.active());}
 public record StatusRequest(@NotNull Boolean active){}
}
