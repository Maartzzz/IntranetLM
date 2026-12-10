import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RatesService } from '../../core/services/rates.service';
import {
  AdditionalService,
  ServiceRateRule,
  ServiceRateRuleRequest,
  RateQuoteResponse,
  RateRange,
  RateRangeRequest,
} from '../../core/models/rates.models';
import { LocationsService } from '../../core/services/locations.service';
import { ClientService } from '../../core/services/clients.service';
import { CargoTypeService } from '../../core/services/cargo-types.service';
import { OperationalZone } from '../../core/models/locations.models';
import { Client } from '../../core/models/clients.models';
import { CargoType } from '../../core/models/cargo-types.models';
@Component({
  selector: 'app-rates',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './rates.component.html',
  styleUrl: './rates.component.scss',
})
export class RatesComponent implements OnInit {
  private api = inject(RatesService);
  private locations = inject(LocationsService);
  private clientsApi = inject(ClientService);
  private cargoApi = inject(CargoTypeService);
  tab: 'services' | 'rules' | 'quote' | 'ranges' = 'services';
  rangeCriterion: 'NONE' | 'WEIGHT' | 'VOLUME' = 'NONE';
  rangeKind: 'weight' | 'volume' = 'weight';
  services: AdditionalService[] = [];
  rules: ServiceRateRule[] = [];
  zones: OperationalZone[] = [];
  clients: Client[] = [];
  cargoTypes: CargoType[] = [];
  weightRanges: RateRange[] = [];
  volumeRanges: RateRange[] = [];
  error = '';
  success = '';
  loading = false;
  rateClientFilter: number | null = null;
  rateTypeFilter: 'ALL' | 'TRANSPORTE' | 'ADICIONAL' = 'ALL';
  destinationSort: 'ASC' | 'DESC' = 'ASC';
  get visibleRules(): ServiceRateRule[] {
    const filtered = this.rules.filter(
      (rule) =>
        (this.rateClientFilter === null ||
          rule.clientId === this.rateClientFilter) &&
        (this.rateTypeFilter === 'ALL' ||
          rule.rateType === this.rateTypeFilter),
    );
    return filtered.sort((a, b) => {
      const zoneA = (a.destinationZoneName || 'Cualquier zona').trim();
      const zoneB = (b.destinationZoneName || 'Cualquier zona').trim();
      const comparison = zoneA.localeCompare(zoneB, 'es', {
        numeric: true,
        sensitivity: 'base',
      });
      return this.destinationSort === 'ASC' ? comparison : -comparison;
    });
  }
  formatRange(
    min: number | null,
    max: number | null,
    unit: 'kg' | 'm³' | string,
  ): string {
    const fmt = (value: number) =>
      new Intl.NumberFormat('es-PE', { maximumFractionDigits: 3 }).format(
        value,
      );
    if (min === null && max === null) return 'Sin rango';
    if (min === null) return `Hasta ${fmt(max!)} ${unit}`;
    if (max === null) return `Desde ${fmt(min)} ${unit}`;
    return `${fmt(min)} – ${fmt(max)} ${unit}`;
  }
  getRuleRangeLabel(rule: ServiceRateRule): string {
    if (
      rule.weightRangeId !== null ||
      rule.minWeightKg !== null ||
      rule.maxWeightKg !== null
    ) {
      return this.formatRange(rule.minWeightKg, rule.maxWeightKg, 'kg');
    }
    if (
      rule.volumeRangeId !== null ||
      rule.minVolumeM3 !== null ||
      rule.maxVolumeM3 !== null
    ) {
      return this.formatRange(rule.minVolumeM3, rule.maxVolumeM3, 'm³');
    }
    return 'Sin rango';
  }

  serviceForm = {
    code: '',
    name: '',
    description: '',
    billingUnit: 'SERVICIO',
  };
  editingService: number | null = null;
  ruleForm: ServiceRateRuleRequest = this.emptyRule();
  editingRule: number | null = null;
  rangeForm: RateRangeRequest = { code: '', minValue: 0, maxValue: null };
  editingRange: number | null = null;
  quoteForm = {
    rateType: 'TRANSPORTE',
    serviceId: null as number | null,
    clientId: null as number | null,
    destinationZoneId: null as number | null,
    originZoneId: null as number | null,
    operationType: '',
    cargoTypeId: null as number | null,
    weightKg: null as number | null,
    volumeM3: null as number | null,
    serviceDate: new Date().toISOString().slice(0, 10),
  };
  quoteResult: RateQuoteResponse | null = null;
  ngOnInit() {
    this.load();
    this.locations
      .listAllZones()
      .subscribe({ next: (x) => (this.zones = x), error: () => {} });
    this.clientsApi
      .getActiveClients()
      .subscribe({ next: (x) => (this.clients = x), error: () => {} });
    this.cargoApi
      .getActiveCargoTypes()
      .subscribe({ next: (x) => (this.cargoTypes = x), error: () => {} });
    this.loadRanges();
  }
  private emptyRule(): ServiceRateRuleRequest {
    return {
      rateType: 'TRANSPORTE',
      serviceId: null,
      clientId: null,
      destinationZoneId: null,
      originZoneId: null,
      operationType: null,
      cargoTypeId: null,
      weightRangeId: null,
      volumeRangeId: null,
      billingUnit: 'VIAJE',
      price: 0,
      currency: 'PEN',
      effectiveFrom: new Date().toISOString().slice(0, 10),
      effectiveTo: null,
      notes: null,
    };
  }
  load() {
    this.loading = true;
    this.api.listServices().subscribe({
      next: (x) => {
        this.services = x;
        this.loading = false;
      },
      error: (e) => {
        this.error = this.msg(e);
        this.loading = false;
      },
    });
    this.api.listRules().subscribe({
      next: (x) => (this.rules = x),
      error: (e) => (this.error = this.msg(e)),
    });
  }
  loadRanges() {
    this.api.listWeightRanges().subscribe({
      next: (x) => (this.weightRanges = x),
      error: (e) => (this.error = this.msg(e)),
    });
    this.api.listVolumeRanges().subscribe({
      next: (x) => (this.volumeRanges = x),
      error: (e) => (this.error = this.msg(e)),
    });
  }
  saveService() {
    this.error = '';
    this.api
      .saveService(
        {
          ...this.serviceForm,
          description: this.serviceForm.description || null,
        },
        this.editingService ?? undefined,
      )
      .subscribe({
        next: () => {
          this.success = 'Servicio guardado.';
          this.serviceForm = {
            code: '',
            name: '',
            description: '',
            billingUnit: 'SERVICIO',
          };
          this.editingService = null;
          this.load();
        },
        error: (e) => (this.error = this.msg(e)),
      });
  }
  editService(x: AdditionalService) {
    this.editingService = x.id;
    this.serviceForm = {
      code: x.code,
      name: x.name,
      description: x.description || '',
      billingUnit: x.billingUnit,
    };
    this.tab = 'services';
  }
  toggleService(x: AdditionalService) {
    this.api.setServiceStatus(x.id, !x.active).subscribe({
      next: () => this.load(),
      error: (e) => (this.error = this.msg(e)),
    });
  }
  saveRule() {
    this.error = '';
    const payload = {
      ...this.ruleForm,
      serviceId:
        this.ruleForm.rateType === 'ADICIONAL' ? this.ruleForm.serviceId : null,
      weightRangeId:
        this.ruleForm.rateType === 'TRANSPORTE'
          ? this.ruleForm.weightRangeId
          : null,
      volumeRangeId:
        this.ruleForm.rateType === 'TRANSPORTE'
          ? this.ruleForm.volumeRangeId
          : null,
      operationType: this.ruleForm.operationType || null,
      notes: this.ruleForm.notes || null,
    };
    this.api.saveRule(payload, this.editingRule ?? undefined).subscribe({
      next: () => {
        this.success = 'Tarifa guardada.';
        this.resetRule();
        this.load();
      },
      error: (e) => (this.error = this.msg(e)),
    });
  }
  resetRule() {
    this.ruleForm = this.emptyRule();
    this.editingRule = null;
    this.rangeCriterion = 'NONE';
  }
  setRangeCriterion(v: 'NONE' | 'WEIGHT' | 'VOLUME') {
    this.rangeCriterion = v;
    this.ruleForm.weightRangeId = null;
    this.ruleForm.volumeRangeId = null;
  }
  editRule(x: ServiceRateRule) {
    this.editingRule = x.id;
    this.rangeCriterion = x.weightRangeId
      ? 'WEIGHT'
      : x.volumeRangeId
        ? 'VOLUME'
        : 'NONE';
    this.ruleForm = {
      rateType: x.rateType,
      serviceId: x.serviceId,
      clientId: x.clientId,
      destinationZoneId: x.destinationZoneId,
      originZoneId: x.originZoneId,
      operationType: x.operationType,
      cargoTypeId: x.cargoTypeId,
      weightRangeId: x.weightRangeId,
      volumeRangeId: x.volumeRangeId,
      billingUnit: x.billingUnit,
      price: x.price,
      currency: x.currency,
      effectiveFrom: x.effectiveFrom,
      effectiveTo: x.effectiveTo,
      notes: x.notes,
    };
    this.tab = 'rules';
  }
  toggleRule(x: ServiceRateRule) {
    this.api.setRuleStatus(x.id, !x.active).subscribe({
      next: () => this.load(),
      error: (e) => (this.error = this.msg(e)),
    });
  }
  saveRange() {
    const call =
      this.rangeKind === 'weight'
        ? this.api.saveWeightRange(
            this.rangeForm,
            this.editingRange ?? undefined,
          )
        : this.api.saveVolumeRange(
            this.rangeForm,
            this.editingRange ?? undefined,
          );
    call.subscribe({
      next: () => {
        this.success = 'Rango guardado.';
        this.rangeForm = { code: '', minValue: 0, maxValue: null };
        this.editingRange = null;
        this.loadRanges();
      },
      error: (e) => (this.error = this.msg(e)),
    });
  }
  editRange(x: RateRange) {
    this.rangeForm = {
      code: x.code,
      minValue: x.minValue,
      maxValue: x.maxValue,
    };
    this.editingRange = x.id;
  }
  toggleRange(x: RateRange) {
    const call =
      this.rangeKind === 'weight'
        ? this.api.setWeightRangeStatus(x.id, !x.active)
        : this.api.setVolumeRangeStatus(x.id, !x.active);
    call.subscribe({
      next: () => this.loadRanges(),
      error: (e) => (this.error = this.msg(e)),
    });
  }
  quote() {
    this.quoteResult = null;
    this.error = '';
    this.api
      .quote({
        ...this.quoteForm,
        operationType: this.quoteForm.operationType || null,
      })
      .subscribe({
        next: (x) => (this.quoteResult = x),
        error: (e) => (this.error = this.msg(e)),
      });
  }
  private msg(e: any) {
    return (
      e?.error?.message ||
      e?.error?.error ||
      'No se pudo completar la operación.'
    );
  }
}
