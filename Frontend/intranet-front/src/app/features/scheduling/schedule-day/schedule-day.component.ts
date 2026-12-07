import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ScheduleOrder } from '../../../core/models/schedule.models';
import { ScheduleService } from '../../../core/services/schedule.service';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { DirectInternalOrderDialogComponent } from './direct-internal-order-dialog.component';
import { VehiclesService, FleetVehicle, DriverOption } from '../../../core/services/vehicles.service';
import { HttpClient } from '@angular/common/http';
import { AuthService } from '../../../core/auth/auth.service';
import { OperationsService } from '../../../core/services/operations.service';
import { InternalServiceOrderDialogComponent } from '../../operations/operation-detail/internal-service-order-dialog/internal-service-order-dialog.component';

type ServiceFilter = 'ALL' | 'FCL' | 'LCL';

@Component({
  selector: 'app-schedule-day',
  standalone: true,
  imports: [CommonModule, MatDialogModule],
  templateUrl: './schedule-day.component.html',
  styleUrl: './schedule-day.component.scss'
})
export class ScheduleDayComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly scheduleService = inject(ScheduleService);
  private readonly dialog = inject(MatDialog);
  private readonly vehiclesApi = inject(VehiclesService);
  private readonly http = inject(HttpClient);
  private readonly authService = inject(AuthService);
  private readonly operationsApi = inject(OperationsService);

  get canAssignVehicle(): boolean { return this.authService.hasPermission('FLEET.EDIT'); }
  get canCreateInternalOrder(): boolean { return this.authService.hasPermission('INTERNAL_ORDERS.CREATE'); }
  get canEditInternalOrder(): boolean { return this.authService.hasPermission('INTERNAL_ORDERS.EDIT'); }
  vehicles: FleetVehicle[] = [];
  drivers: DriverOption[] = [];

  dateKey = '';
  weekStart = '';
  dayDate: Date | null = null;
  scheduled: ScheduleOrder[] = [];
  loading = false;
  errorMessage = '';
  searchTerm = '';
  serviceFilter: ServiceFilter = 'ALL';

  ngOnInit(): void {
    this.vehiclesApi.listActive().subscribe({ next: rows => this.vehicles = rows.filter(v => v.type !== 'CARRETA') });
    this.vehiclesApi.getDrivers().subscribe({ next: rows => this.drivers = rows });
    this.route.paramMap.subscribe(params => {
      this.dateKey = params.get('date') ?? '';
      this.weekStart = this.route.snapshot.queryParamMap.get('weekStart') ?? '';
      if (!this.isValidDateKey(this.dateKey)) {
        this.errorMessage = 'La fecha seleccionada no es válida.';
        return;
      }
      this.dayDate = this.parseDate(this.dateKey);
      this.loadDay();
    });
  }

  get filteredOrders(): ScheduleOrder[] {
    const term = this.searchTerm.trim().toLocaleLowerCase();
    return this.scheduled.filter(order => {
      const matchesType = this.serviceFilter === 'ALL' || order.serviceType === this.serviceFilter;
      const searchable = [
        order.internalOrderNumber,
        order.clientOrderNumber,
        order.clientName,
        order.reference,
        order.providerName,
        order.fclDetail?.containerNumber
      ].filter(value => value !== null && value !== undefined).join(' ').toLocaleLowerCase();
      return matchesType && (!term || searchable.includes(term));
    });
  }

  get fclOrders(): ScheduleOrder[] {
    return this.filteredOrders.filter(order => order.serviceType === 'FCL');
  }

  get lclOrders(): ScheduleOrder[] {
    return this.filteredOrders.filter(order => order.serviceType === 'LCL');
  }

  get otherOrders(): ScheduleOrder[] {
    return this.filteredOrders.filter(order => order.serviceType !== 'FCL' && order.serviceType !== 'LCL');
  }

  setFilter(filter: ServiceFilter): void {
    this.serviceFilter = filter;
  }

  /** Resuelve la unidad actual usando primero la relación y luego la fotografía histórica. */
  selectedVehicleId(order: ScheduleOrder): number | '' {
    if (order.vehicleId != null) return order.vehicleId;
    const plate = order.assignedVehiclePlate?.trim().toLocaleLowerCase();
    if (!plate) return '';
    return this.vehicles.find(vehicle => vehicle.plate?.trim().toLocaleLowerCase() === plate)?.id ?? '';
  }

  /** Resuelve el chofer actual usando el ID o, como respaldo, los datos históricos. */
  selectedDriverId(order: ScheduleOrder): number | '' {
    if (order.assignedDriverId != null) return order.assignedDriverId;
    const username = order.assignedDriverUsername?.trim().toLocaleLowerCase();
    const name = order.assignedDriverName?.trim().toLocaleLowerCase();
    const driver = this.drivers.find(item =>
      (username && item.username?.trim().toLocaleLowerCase() === username) ||
      (name && item.fullName?.trim().toLocaleLowerCase() === name)
    );
    return driver?.id ?? '';
  }

  hasVehicleOption(order: ScheduleOrder): boolean {
    const selectedId = this.selectedVehicleId(order);
    return selectedId !== '' && !this.vehicles.some(vehicle => vehicle.id === selectedId);
  }

  assignVehicle(order: ScheduleOrder, value: string): void {
    if (!this.canAssignVehicle) return;
    const vehicleId = value ? Number(value) : null;
    this.http.patch(`/api/internal-service-orders/${order.id}/vehicle`, { vehicleId, driverId: vehicleId ? this.selectedDriverId(order) || null : null }).subscribe({
      next: () => this.loadDay(),
      error: err => { this.errorMessage = err?.error?.message || 'No se pudo asignar el vehículo.'; }
    });
  }

  assignDriver(order: ScheduleOrder, value: string): void {
    const vehicleId = this.selectedVehicleId(order);
    if (!this.canAssignVehicle || vehicleId === '') return;
    const driverId = value ? Number(value) : null;
    this.http.patch(`/api/internal-service-orders/${order.id}/vehicle`, {
      vehicleId,
      driverId
    }).subscribe({
      next: () => this.loadDay(),
      error: err => { this.errorMessage = err?.error?.message || 'No se pudo asignar el chofer.'; }
    });
  }

  openConfigureOrder(order: ScheduleOrder): void {
    if (!this.canEditInternalOrder) return;
    this.operationsApi.getInternalServiceOrders(order.clientId).subscribe({
      next: rows => {
        const fullOrder = rows.find(item => item.id === order.id);
        if (!fullOrder) {
          this.errorMessage = 'No se pudo recuperar el detalle completo de la O/S interna.';
          return;
        }
        const clientOrder: any = {
          id: fullOrder.clientServiceOrderId ?? 0,
          clientOrderNumber: fullOrder.clientOrderNumber,
          clientId: fullOrder.clientId,
          clientName: fullOrder.clientName,
          operationId: null,
          operationNumber: null,
          reference: fullOrder.reference,
          serviceType: fullOrder.serviceType,
          receivedDate: null,
          estimatedArrivalDate: null,
          origin: fullOrder.originName,
          destination: fullOrder.destinationName,
          observation: fullOrder.observations,
          statusId: 0,
          statusName: '',
          statusColor: null,
          fclQuantities: [],
          totalPackages: null,
          createdAt: '', updatedAt: '', active: true
        };
        const dialogRef = this.dialog.open(InternalServiceOrderDialogComponent, {
          width: '860px', maxWidth: '96vw', maxHeight: '92vh', autoFocus: false,
          data: { clientOrder, distribution: { fcl: [], availablePackages: null }, order: fullOrder }
        });
        dialogRef.afterClosed().subscribe(result => { if (result) this.loadDay(); });
      },
      error: err => { this.errorMessage = err?.error?.message || 'No se pudo cargar la O/S para editarla.'; }
    });
  }

  openCreateInternalOrder(): void {
    if (!this.canCreateInternalOrder) return;
    const dialogRef = this.dialog.open(DirectInternalOrderDialogComponent, {
      width: '760px', maxWidth: '96vw', maxHeight: '92vh',
      data: { scheduledDate: this.dateKey },
      autoFocus: false
    });
    dialogRef.afterClosed().subscribe(result => {
      if (result) this.loadDay();
    });
  }

  loadDay(): void {
    this.loading = true;
    this.errorMessage = '';
    this.scheduleService.getSchedule(this.dateKey, this.dateKey).subscribe({
      next: response => {
        this.scheduled = response.scheduled ?? [];
        this.loading = false;
      },
      error: error => {
        this.errorMessage = error?.error?.message
          || error?.error?.error
          || 'No se pudo cargar la programación del día.';
        this.loading = false;
      }
    });
  }

  goBackToWeek(): void {
    const queryParams = this.isValidDateKey(this.weekStart) ? { weekStart: this.weekStart } : undefined;
    this.router.navigate(['/scheduling'], { queryParams });
  }

  private isValidDateKey(value: string): boolean {
    return /^\d{4}-\d{2}-\d{2}$/.test(value) && !Number.isNaN(new Date(`${value}T00:00:00`).getTime());
  }

  private parseDate(value: string): Date {
    const [year, month, day] = value.split('-').map(Number);
    return new Date(year, month - 1, day);
  }
}
