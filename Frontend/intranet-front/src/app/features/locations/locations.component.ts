import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { ClientService } from '../../core/services/clients.service';
import { LocationsService } from '../../core/services/locations.service';
import { Client } from '../../core/models/clients.models';
import { ClientSubclient, ClientSubclientLocation, Location, LocationRequest, LocationType, LocationUsageType, OperationalZone, LocationZoneAssignment } from '../../core/models/locations.models';

@Component({
  selector: 'app-locations',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './locations.component.html',
  styleUrl: './locations.component.scss'
})
export class LocationsComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly clientsApi = inject(ClientService);
  private readonly api = inject(LocationsService);

  clients: Client[] = [];
  relations: ClientSubclient[] = [];
  locations: Location[] = [];
  zones: OperationalZone[] = [];
  zoneByLocation: Record<number, LocationZoneAssignment | null> = {};
  zoneSelections: Record<number, number | null> = {};
  zoneHistoryByLocation: Record<number, LocationZoneAssignment[]> = {};
  historyVisible: Record<number, boolean> = {};
  zoneStartAtByLocation: Record<number, string> = {};
  zoneReasonByLocation: Record<number, string> = {};
  newZone = { code: '', name: '', description: '' };
  showZoneForm = false;
  relationLocations: ClientSubclientLocation[] = [];
  selectedClientId: number | null = null;
  selectedRelationId: number | null = null;
  canManage = false;
  get canCreate(): boolean { return this.auth.hasPermission('LOCATIONS.CREATE'); }
  get canEdit(): boolean { return this.auth.hasPermission('LOCATIONS.EDIT'); }
  get canChangeStatus(): boolean { return this.auth.hasPermission('LOCATIONS.DELETE'); }
  loading = false;
  saving = false;
  error = '';
  success = '';
  showLocationForm = false;
  showAssociationForm = false;

  locationForm: LocationRequest = this.emptyLocation();
  association = { locationId: 0, usageType: 'AMBOS' as LocationUsageType, contactName: '', contactPhone: '', operatingHours: '', instructions: '' };

  readonly locationTypes: { value: LocationType; label: string }[] = [
    { value: 'ALMACEN', label: 'Almacén' }, { value: 'DEPOSITO', label: 'Depósito' },
    { value: 'PUERTO', label: 'Puerto' }, { value: 'PLANTA', label: 'Planta' },
    { value: 'CENTRO_DISTRIBUCION', label: 'Centro de distribución' }, { value: 'OTRO', label: 'Otro' }
  ];
  readonly usageTypes: { value: LocationUsageType; label: string }[] = [
    { value: 'RECOJO', label: 'Recojo' }, { value: 'ENTREGA', label: 'Entrega' }, { value: 'AMBOS', label: 'Ambos' }
  ];

  ngOnInit(): void {
    this.auth.getCurrentUser().subscribe({
      next: user => {
        this.canManage = this.auth.hasAnyPermission('LOCATIONS.CREATE', 'LOCATIONS.EDIT', 'LOCATIONS.DELETE');
        this.loadInitial();
      },
      error: () => this.error = 'No se pudo validar el usuario actual.'
    });
  }

  private loadInitial(): void {
    this.loading = true;
    forkJoin({
      clients: this.canManage ? this.clientsApi.getAllClients() : this.clientsApi.getActiveClients(),
      locations: this.canManage ? this.api.listAll() : this.api.listActive(),
      zones: this.api.listZones()
    }).subscribe({
      next: result => { this.clients = result.clients.filter(c => c.active); this.locations = result.locations; this.zones = result.zones; this.loadCurrentZones(); this.loading = false; },
      error: () => { this.error = 'No se pudieron cargar clientes y ubicaciones.'; this.loading = false; }
    });
  }

  private loadCurrentZones(): void {
    if (!this.locations.length) return;
    forkJoin(this.locations.map(location => this.api.currentZone(location.id))).subscribe({
      next: rows => {
        this.zoneByLocation = {};
        rows.forEach((assignment, index) => {
          const locationId = this.locations[index].id;
          this.zoneByLocation[locationId] = assignment;
          this.zoneSelections[locationId] = assignment?.zoneId ?? null;
          this.zoneStartAtByLocation[locationId] ??= this.localDateTimeNow();
          this.zoneReasonByLocation[locationId] ??= '';
        });
      },
      error: () => this.error = 'No se pudieron consultar las zonas asignadas.'
    });
  }

  createZone(): void {
    if (!this.canCreate || !this.newZone.code.trim() || !this.newZone.name.trim()) return;
    this.saving = true; this.error = '';
    this.api.createZone({ code: this.newZone.code, name: this.newZone.name, description: this.nullable(this.newZone.description) }).subscribe({
      next: zone => { this.zones = [...this.zones, zone].sort((a,b) => a.name.localeCompare(b.name)); this.newZone = { code: '', name: '', description: '' }; this.showZoneForm = false; this.success = 'Zona creada correctamente.'; this.saving = false; },
      error: err => { this.error = err?.error?.message || 'No se pudo crear la zona.'; this.saving = false; }
    });
  }

  toggleZoneStatus(zone: OperationalZone): void {
    if (!this.canChangeStatus) return;
    this.api.changeZoneStatus(zone.id, !zone.active).subscribe({
      next: updated => this.zones = this.zones.map(item => item.id === updated.id ? updated : item),
      error: err => this.error = err?.error?.message || 'No se pudo cambiar el estado de la zona.'
    });
  }

  toggleZoneHistory(location: Location): void {
    const visible = !this.historyVisible[location.id];
    this.historyVisible[location.id] = visible;
    if (!visible || this.zoneHistoryByLocation[location.id]) return;
    this.api.zoneHistory(location.id).subscribe({
      next: rows => this.zoneHistoryByLocation[location.id] = rows,
      error: () => this.error = 'No se pudo consultar el historial de zonas.'
    });
  }

  assignZone(location: Location): void {
    if (!this.canEdit) return;
    const zoneId = this.zoneSelections[location.id];
    if (!zoneId) return;
    this.saving = true; this.error = ''; this.success = '';
    const startAt = this.zoneStartAtByLocation[location.id] || this.localDateTimeNow();
    const reason = this.zoneReasonByLocation[location.id] || '';
    this.api.assignZone(location.id, { zoneId, startAt, reason: this.nullable(reason) }).subscribe({
      next: assignment => { this.zoneByLocation[location.id] = assignment; this.success = `Zona ${assignment.zoneName} asignada a ${location.name}.`; this.saving = false; this.zoneReasonByLocation[location.id] = ''; this.zoneStartAtByLocation[location.id] = this.localDateTimeNow(); },
      error: err => { this.error = err?.error?.message || 'No se pudo asignar la zona.'; this.saving = false; }
    });
  }

  onClientChange(): void {
    this.selectedRelationId = null; this.relations = []; this.relationLocations = [];
    if (!this.selectedClientId) return;
    this.api.listClientSubclients(this.selectedClientId).subscribe({
      next: rows => { this.relations = rows.filter(r => r.active); },
      error: () => this.error = 'No se pudieron cargar los subclientes del cliente seleccionado.'
    });
  }

  onRelationChange(): void {
    this.relationLocations = [];
    if (!this.selectedRelationId) return;
    (this.canManage ? this.api.listAllRelationLocations(this.selectedRelationId) : this.api.listRelationLocations(this.selectedRelationId)).subscribe({
      next: rows => this.relationLocations = rows,
      error: () => this.error = 'No se pudieron cargar las ubicaciones de esta relación.'
    });
  }

  createLocation(): void {
    if (!this.canCreate) return;
    if (!this.locationForm.name.trim() || !this.locationForm.address.trim()) return;
    this.saving = true; this.error = ''; this.success = '';
    this.api.create(this.locationForm).subscribe({
      next: result => {
        const location = result.location;
        this.locations = [location, ...this.locations.filter(item => item.id !== location.id)];
        this.locationForm = this.emptyLocation(); this.showLocationForm = false;
        this.association.locationId = location.id;
        this.success = result.reused
          ? 'La ubicación ya existía en el catálogo. Se reutilizará el registro existente.'
          : 'Ubicación registrada. Ahora puedes asociarla a la relación seleccionada.';
        this.saving = false; this.showAssociationForm = !!this.selectedRelationId;
      },
      error: err => { this.error = err?.error?.message || 'No se pudo registrar la ubicación.'; this.saving = false; }
    });
  }

  addAssociation(): void {
    if (!this.canEdit) return;
    if (!this.selectedRelationId || !this.association.locationId) return;
    this.saving = true; this.error = ''; this.success = '';
    this.api.addRelationLocation(this.selectedRelationId, {
      locationId: this.association.locationId, usageType: this.association.usageType,
      contactName: this.nullable(this.association.contactName), contactPhone: this.nullable(this.association.contactPhone),
      operatingHours: this.nullable(this.association.operatingHours), instructions: this.nullable(this.association.instructions)
    }).subscribe({
      next: row => { this.relationLocations = [...this.relationLocations, row]; this.showAssociationForm = false; this.association = this.emptyAssociation(); this.success = 'Ubicación asociada correctamente.'; this.saving = false; },
      error: err => { this.error = err?.error?.message || 'No se pudo asociar la ubicación. Verifica que no esté asociada previamente.'; this.saving = false; }
    });
  }

  toggleAssociation(row: ClientSubclientLocation): void {
    if (!this.canChangeStatus) return;
    this.api.changeRelationLocationStatus(row.id, !row.active).subscribe({
      next: updated => { this.relationLocations = this.relationLocations.map(x => x.id === updated.id ? updated : x); },
      error: () => this.error = 'No se pudo cambiar el estado de la asociación.'
    });
  }

  toggleLocation(row: Location): void {
    if (!this.canChangeStatus) return;
    this.api.changeStatus(row.id, !row.active).subscribe({
      next: updated => this.locations = this.locations.map(x => x.id === updated.id ? updated : x),
      error: () => this.error = 'No se pudo cambiar el estado de la ubicación.'
    });
  }

  get availableLocations(): Location[] {
    const alreadyActive = new Set(this.relationLocations.filter(row => row.active).map(row => row.locationId));
    return this.locations.filter(location => location.active && !alreadyActive.has(location.id));
  }

  private localDateTimeNow(): string { const now = new Date(); return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 16); }
  private nullable(value: string): string | null { const v = value.trim(); return v || null; }
  private emptyLocation(): LocationRequest {
    return { name: '', locationType: 'OTRO', address: '', reference: null, district: null, province: null, department: null, latitude: null, longitude: null };
  }
  private emptyAssociation() {
    return { locationId: 0, usageType: 'AMBOS' as LocationUsageType, contactName: '', contactPhone: '', operatingHours: '', instructions: '' };
  }
}
