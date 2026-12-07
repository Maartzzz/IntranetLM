import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import {
  DriverOption,
  DriverVehicleAssignment,
  DriverVehicleAssignmentRequest,
  FleetVehicle,
  VehicleCoupling,
  VehicleCouplingRequest,
  VehicleRequest,
  VehiclesService,
  VehicleType
} from '../../core/services/vehicles.service';

interface VehicleForm extends VehicleRequest {}
interface CouplingForm extends Omit<VehicleCouplingRequest, 'tractorId' | 'trailerId'> { tractorId: number | null; trailerId: number | null; }
interface AssignmentForm extends Omit<DriverVehicleAssignmentRequest, 'driverId' | 'vehicleId'> { driverId: number | null; vehicleId: number | null; }
type VehicleTypeFilter = 'TODOS' | VehicleType;
type RelationFilter = 'TODOS' | 'VINCULADO' | 'SIN_VINCULO';

@Component({
  selector: 'app-vehicles',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './vehicles.component.html',
  styleUrl: './vehicles.component.scss'
})
export class VehiclesComponent implements OnInit {
  private readonly vehiclesApi = inject(VehiclesService);
  private readonly auth = inject(AuthService);

  vehicles: FleetVehicle[] = [];
  history: VehicleCoupling[] = [];
  drivers: DriverOption[] = [];
  assignments: DriverVehicleAssignment[] = [];
  loading = false;
  error = '';
  success = '';
  warnings: string[] = [];
  showForm = false;
  showCoupling = false;
  showAssignment = false;
  showDetail = false;
  editingId: number | null = null;
  selectedVehicle: FleetVehicle | null = null;
  searchText = '';
  filterType: VehicleTypeFilter = 'TODOS';
  filterStatus: 'TODOS' | 'ACTIVOS' | 'INACTIVOS' = 'ACTIVOS';
  filterRelation: RelationFilter = 'TODOS';
  filterDriverRelation: RelationFilter = 'TODOS';
  filterDriverId: number | null = null;
  form: VehicleForm = this.empty();
  coupling: CouplingForm = this.emptyCoupling();
  assignment: AssignmentForm = this.emptyAssignment();

  get canEdit(): boolean { return this.auth.hasPermission('FLEET.EDIT'); }
  get canCreate(): boolean { return this.auth.hasPermission('FLEET.CREATE'); }

  ngOnInit(): void { this.load(); }

  private empty(): VehicleForm {
    return { plate: '', type: 'FURGON', brand: '', model: '', capacityDescription: '', active: true, observations: '' };
  }

  private emptyCoupling(): CouplingForm {
    return { tractorId: null, trailerId: null, startAt: this.localDateTime(), reason: 'REASIGNACION', observations: null };
  }

  private emptyAssignment(): AssignmentForm {
    return { driverId: null, vehicleId: null, startAt: this.localDateTime(), reason: 'ASIGNACION', observations: null, habitual: false };
  }

  private localDateTime(): string {
    const now = new Date();
    return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  }

  load(): void {
    this.loading = true;
    this.vehiclesApi.listAll().subscribe({
      next: rows => { this.vehicles = rows; this.loading = false; this.refreshSelectedVehicle(); },
      error: error => { this.success = ''; this.error = error?.error?.message || 'No se pudo cargar el catálogo'; this.loading = false; }
    });
    this.vehiclesApi.getCouplingHistory().subscribe({
      next: rows => this.history = rows,
      error: () => this.history = []
    });
    this.vehiclesApi.getDrivers().subscribe({
      next: rows => this.drivers = rows,
      error: error => { this.success = ''; this.error = error?.error?.message || 'No se pudo cargar la lista de choferes'; }
    });
    this.vehiclesApi.getAssignments().subscribe({
      next: rows => this.assignments = rows,
      error: error => { this.success = ''; this.error = error?.error?.message || 'No se pudieron cargar las asignaciones'; }
    });
  }

  get filteredVehicles(): FleetVehicle[] {
    const term = this.searchText.trim().toLocaleLowerCase();
    return this.vehicles.filter(vehicle => {
      if (this.filterType !== 'TODOS' && vehicle.type !== this.filterType) return false;
      if (this.filterStatus === 'ACTIVOS' && !vehicle.active) return false;
      if (this.filterStatus === 'INACTIVOS' && vehicle.active) return false;
      if (term && ![vehicle.plate, vehicle.brand, vehicle.model, vehicle.capacityDescription]
        .some(value => (value || '').toLocaleLowerCase().includes(term))) return false;
      if (this.filterType === 'TRACTO' || this.filterType === 'CARRETA') {
        const coupled = vehicle.type === 'TRACTO' ? !!vehicle.currentTrailerPlate : !!vehicle.currentTractorPlate;
        if (this.filterRelation === 'VINCULADO' && !coupled) return false;
        if (this.filterRelation === 'SIN_VINCULO' && coupled) return false;
      }
      if (vehicle.type !== 'CARRETA') {
        const assigned = this.activeAssignments.some(item => item.vehicleId === vehicle.id);
        if (this.filterDriverRelation === 'VINCULADO' && !assigned) return false;
        if (this.filterDriverRelation === 'SIN_VINCULO' && assigned) return false;
        if (this.filterDriverId !== null && !this.activeAssignments.some(item => item.vehicleId === vehicle.id && item.driverId === this.filterDriverId)) return false;
      }
      return true;
    });
  }

  onFilterTypeChange(): void {
    this.filterRelation = 'TODOS';
    this.filterDriverRelation = 'TODOS';
    this.filterDriverId = null;
  }

  get tractors(): FleetVehicle[] { return this.vehicles.filter(vehicle => vehicle.type === 'TRACTO' && vehicle.active); }
  get trailers(): FleetVehicle[] { return this.vehicles.filter(vehicle => vehicle.type === 'CARRETA' && vehicle.active); }
  get assignableVehicles(): FleetVehicle[] { return this.vehicles.filter(vehicle => vehicle.active && vehicle.type !== 'CARRETA'); }
  get activeAssignments(): DriverVehicleAssignment[] {
    const now = Date.now();
    return this.assignments.filter(item => !item.endAt && new Date(item.startAt).getTime() <= now);
  }
  get editingVehicle(): FleetVehicle | undefined { return this.vehicles.find(vehicle => vehicle.id === this.editingId); }

  vehicleAssignments(vehicleId: number): DriverVehicleAssignment[] {
    return this.activeAssignments.filter(item => item.vehicleId === vehicleId)
      .sort((a, b) => Number(b.habitual) - Number(a.habitual));
  }

  driversForVehicle(vehicleId: number): string {
    const rows = this.vehicleAssignments(vehicleId);
    if (!rows.length) return 'Sin chofer asignado';
    const habitual = rows.find(row => row.habitual);
    const names = rows.map(row => row.driverName);
    return habitual ? `${habitual.driverName} (habitual)${names.length > 1 ? ` · +${names.length - 1}` : ''}` : names.join(', ');
  }

  newVehicle(): void {
    if (!this.canCreate) return;
    this.editingId = null;
    this.form = this.empty();
    this.showForm = true;
    this.error = '';
    this.success = '';
  }

  edit(vehicle: FleetVehicle): void {
    if (!this.canEdit) return;
    this.editingId = vehicle.id;
    this.form = this.formFromVehicle(vehicle);
    this.showForm = true;
    this.error = '';
    this.success = '';
  }

  private formFromVehicle(vehicle: FleetVehicle): VehicleForm {
    return {
      plate: vehicle.plate,
      type: vehicle.type,
      brand: vehicle.brand || '',
      model: vehicle.model || '',
      capacityDescription: vehicle.capacityDescription || '',
      active: vehicle.active,
      observations: vehicle.observations || ''
    };
  }

  save(closeAfterSave = false): void {
    if (this.editingId ? !this.canEdit : !this.canCreate) return;
    const request = this.editingId
      ? this.vehiclesApi.updateVehicle(this.editingId, this.form)
      : this.vehiclesApi.createVehicle(this.form);
    request.subscribe({
      next: saved => {
        this.editingId = saved.id;
        this.vehicles = [...this.vehicles.filter(vehicle => vehicle.id !== saved.id), saved]
          .sort((a, b) => a.type.localeCompare(b.type) || a.plate.localeCompare(b.plate));
        this.form = this.formFromVehicle(saved);
        this.success = this.showForm && !closeAfterSave
          ? 'Vehículo guardado. Ya puedes gestionar su acoplamiento y choferes asignados.'
          : 'Vehículo guardado';
        this.error = '';
        this.load();
        if (closeAfterSave) this.showForm = false;
      },
      error: error => { this.success = ''; this.error = error?.error?.message || 'No se pudo guardar'; }
    });
  }

  openDetail(vehicle: FleetVehicle): void {
    this.selectedVehicle = vehicle;
    this.showDetail = true;
  }

  private refreshSelectedVehicle(): void {
    if (this.selectedVehicle) this.selectedVehicle = this.vehicles.find(vehicle => vehicle.id === this.selectedVehicle?.id) || this.selectedVehicle;
  }

  openCoupling(vehicle?: FleetVehicle): void {
    if (!this.canEdit) return;
    this.coupling = this.emptyCoupling();
    if (vehicle?.type === 'TRACTO') this.coupling.tractorId = vehicle.id;
    if (vehicle?.type === 'CARRETA') this.coupling.trailerId = vehicle.id;
    this.showCoupling = true;
  }

  saveCoupling(): void {
    if (!this.canEdit) return;
    this.vehiclesApi.createCoupling({ ...this.coupling, tractorId: this.coupling.tractorId || 0, trailerId: this.coupling.trailerId || 0 }).subscribe({
      next: () => {
        this.showCoupling = false;
        this.success = 'Acoplamiento registrado';
        this.error = '';
        this.load();
      },
      error: error => { this.success = ''; this.error = error?.error?.message || 'No se pudo registrar el acoplamiento'; }
    });
  }

  onAssignmentVehicleChange(vehicleId: number | null): void {
    this.assignment.habitual = vehicleId
      ? !this.vehicleAssignments(vehicleId).some(item => item.habitual)
      : false;
  }

  openAssignment(vehicle?: FleetVehicle): void {
    if (!this.canEdit) return;
    this.assignment = this.emptyAssignment();
    if (vehicle) {
      this.assignment.vehicleId = vehicle.id;
      this.assignment.habitual = !this.vehicleAssignments(vehicle.id).some(item => item.habitual);
    }
    this.warnings = [];
    this.showAssignment = true;
  }

  saveAssignment(): void {
    if (!this.canEdit || !this.assignment.driverId || !this.assignment.vehicleId) return;
    this.vehiclesApi.createAssignment({ ...this.assignment, driverId: this.assignment.driverId!, vehicleId: this.assignment.vehicleId! }).subscribe({
      next: result => {
        this.warnings = result.warnings || [];
        this.showAssignment = false;
        this.success = 'Asignación chofer–vehículo registrada';
        this.error = '';
        this.load();
      },
      error: error => { this.success = ''; this.error = error?.error?.message || 'No se pudo registrar la asignación'; }
    });
  }

  markHabitual(item: DriverVehicleAssignment): void {
    if (!this.canEdit || item.habitual) return;
    this.vehiclesApi.markHabitual(item.id).subscribe({
      next: () => { this.success = 'Chofer habitual actualizado'; this.error = ''; this.load(); },
      error: error => { this.success = ''; this.error = error?.error?.message || 'No se pudo actualizar el chofer habitual'; }
    });
  }

  closeAssignment(item: DriverVehicleAssignment): void {
    if (!this.canEdit) return;
    this.vehiclesApi.closeAssignment(item.id).subscribe({
      next: () => { this.success = 'Asignación finalizada'; this.error = ''; this.load(); },
      error: error => { this.success = ''; this.error = error?.error?.message || 'No se pudo finalizar la asignación'; }
    });
  }
}
