import { Component, inject } from '@angular/core';
import {
  FormArray,
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef,
} from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ClientServiceOrder } from '../../../../core/models/client-service-orders.models';
import {
  InternalServiceOrder,
  InternalServiceOrderRequest,
} from '../../../../core/models/internal-service-orders.models';
import {
  Location,
  ClientSubclientLocation,
} from '../../../../core/models/locations.models';
import { CargoType } from '../../../../core/models/cargo-types.models';
import { Status } from '../../../../core/models/operations.models';
import { LocationsService } from '../../../../core/services/locations.service';
import { CargoTypeService } from '../../../../core/services/cargo-types.service';
import { OperationsService } from '../../../../core/services/operations.service';
import {
  VehiclesService,
  FleetVehicle,
  DriverOption,
} from '../../../../core/services/vehicles.service';
import { RatesService } from '../../../../core/services/rates.service';
import { RateQuoteResponse } from '../../../../core/models/rates.models';

interface FclRowValue {
  cargoTypeId: number;
  containerNumber: string;
  cubicMeters: number | null;
  returnDueDate: string;
  memo: string;
}

interface LclRowValue {
  packages: number;
  weightKg: number | null;
  cubicMeters: number | null;
}

interface RatePreview {
  loading: boolean;
  result: RateQuoteResponse | null;
  error: string | null;
}

@Component({
  selector: 'app-internal-service-order-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './internal-service-order-dialog.component.html',
  styleUrl: './internal-service-order-dialog.component.scss',
})
export class InternalServiceOrderDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(OperationsService);
  private readonly locationsApi = inject(LocationsService);
  private readonly cargoApi = inject(CargoTypeService);
  private readonly vehiclesApi = inject(VehiclesService);
  private readonly ratesApi = inject(RatesService);
  readonly data = inject<{
    clientOrder: ClientServiceOrder;
    distribution: import('../../../../core/models/internal-service-orders.models').ClientServiceOrderDistribution;
    clientSubclientId?: number | null;
    order?: InternalServiceOrder;
  }>(MAT_DIALOG_DATA);
  readonly editing = !!this.data.order;
  private readonly ref = inject(
    MatDialogRef<InternalServiceOrderDialogComponent>,
  );

  locations: Location[] = [];
  originLocations: Array<Location | ClientSubclientLocation> = [];
  destinationLocations: Array<Location | ClientSubclientLocation> = [];
  usesSubclientLocations = false;
  cargoTypes: CargoType[] = [];
  statuses: Status[] = [];
  vehicles: FleetVehicle[] = [];
  drivers: DriverOption[] = [];
  private driverSelectionChanged = false;
  loading = true;
  saving = false;
  errorMessage = '';
  fclRatePreviews: RatePreview[] = [];
  lclRatePreviews: RatePreview[] = [];
  private rateRequestVersion = 0;

  readonly common = this.fb.nonNullable.group({
    originLocationId: [0, [Validators.required, Validators.min(1)]],
    destinationLocationId: [0, [Validators.required, Validators.min(1)]],
    statusId: [0],
    scheduledDate: [''],
    observations: [''],
    vehicleId: [0],
    driverId: [0],
    fclRows: this.fb.array<FormGroup>([]),
    lclRows: this.fb.array<FormGroup>([]),
  });

  get fclRows(): FormArray<FormGroup> {
    return this.common.controls.fclRows;
  }
  get lclRows(): FormArray<FormGroup> {
    return this.common.controls.lclRows;
  }

  get containerCargoTypes(): CargoType[] {
    return this.cargoTypes.filter((type) => type.container);
  }

  private get lclCargoTypeId(): number | null {
    const cargoSuelta = this.cargoTypes.find(
      (type) => (type.name ?? '').trim().toLocaleUpperCase() === 'CARGA SUELTA',
    );
    return (
      cargoSuelta?.id ??
      this.cargoTypes.find((type) => !type.container)?.id ??
      null
    );
  }

  constructor() {
    const locationsRequest = this.data.clientSubclientId
      ? this.locationsApi.listRelationLocations(this.data.clientSubclientId)
      : this.locationsApi.listActive();

    forkJoin({
      locations: locationsRequest,
      cargoTypes: this.cargoApi.getActiveCargoTypes(),
      statuses: this.api.getStatuses('OS_INTERNA'),
      vehicles: this.vehiclesApi.listActive(),
      drivers: this.vehiclesApi.getDrivers(),
    }).subscribe({
      next: (result) => {
        this.usesSubclientLocations = !!this.data.clientSubclientId;
        if (this.usesSubclientLocations) {
          const relationLocations = (
            result.locations as ClientSubclientLocation[]
          ).filter((x) => x.active);
          this.originLocations = relationLocations.filter(
            (x) => x.usageType === 'RECOJO' || x.usageType === 'AMBOS',
          );
          this.destinationLocations = relationLocations.filter(
            (x) => x.usageType === 'ENTREGA' || x.usageType === 'AMBOS',
          );
        } else {
          this.locations = (result.locations as Location[]).filter(
            (x) => x.active,
          );
          this.originLocations = this.locations;
          this.destinationLocations = this.locations;
        }
        // Cargar todos los tipos activos: LCL necesita el tipo CARGA SUELTA
        // y FCL solo muestra los tipos de contenedor en su selector.
        this.cargoTypes = result.cargoTypes.filter((x) => x.active);
        this.statuses = result.statuses;
        this.vehicles = result.vehicles.filter((v) => v.type !== 'CARRETA');
        this.drivers = result.drivers;
        if (this.editing && this.data.order) {
          const order = this.data.order;
          this.common.patchValue({
            originLocationId: order.originLocationId,
            destinationLocationId: order.destinationLocationId,
            statusId: order.statusId ?? 0,
            scheduledDate: order.scheduledDate ?? '',
            observations: order.observations ?? '',
            vehicleId: order.vehicleId ?? 0,
            driverId: order.assignedDriverId ?? 0,
          });
          const detail = (order.detail ?? {}) as any;
          if (this.isFcl) this.addFclRow(detail.cargoTypeId ?? 0, detail);
          else this.addLclRow(detail.packages ?? 0, detail);
        } else if (this.data.clientOrder.serviceType === 'FCL') {
          for (const item of this.data.distribution.fcl)
            for (let i = 0; i < item.available; i++)
              this.addFclRow(item.cargoTypeId);
        } else this.addLclRow(this.data.distribution.availablePackages ?? 0);
        this.loading = false;
        this.common.controls.originLocationId.valueChanges.subscribe(() =>
          this.refreshRatePreviews(),
        );
        this.common.controls.destinationLocationId.valueChanges.subscribe(() =>
          this.refreshRatePreviews(),
        );
        this.common.controls.scheduledDate.valueChanges.subscribe(() =>
          this.refreshRatePreviews(),
        );
        this.fclRows.valueChanges.subscribe(() => this.refreshRatePreviews());
        this.lclRows.valueChanges.subscribe(() => this.refreshRatePreviews());
        this.refreshRatePreviews();
      },
      error: (err) => {
        console.error(err);
        this.errorMessage =
          'No se pudieron cargar ubicaciones, tipos de contenedor o estados.';
        this.loading = false;
      },
    });
  }

  locationId(location: Location | ClientSubclientLocation): number {
    return 'locationId' in location ? location.locationId : location.id;
  }

  locationLabel(location: Location | ClientSubclientLocation): string {
    return 'locationName' in location
      ? `${location.locationName} · ${location.address}`
      : `${location.name} · ${location.address}`;
  }

  onVehicleChange(vehicleId: number): void {
    this.driverSelectionChanged = false;
    if (!vehicleId) {
      this.common.controls.driverId.setValue(0);
      return;
    }
    // El selector de chofer permanece disponible aunque la unidad no tenga
    // chofer habitual. Si existe uno, se propone como valor inicial, pero el
    // usuario puede elegir cualquier otro desde el selector.
    this.vehiclesApi.getHabitualDriver(vehicleId).subscribe({
      next: (driver) => {
        if (
          this.driverSelectionChanged ||
          this.common.controls.vehicleId.value !== vehicleId
        )
          return;
        if (driver?.id) this.common.controls.driverId.setValue(driver.id);
      },
      error: () =>
        (this.errorMessage =
          'No se pudo consultar el chofer habitual de la unidad. Puedes seleccionar el chofer manualmente.'),
    });
  }

  onDriverChange(): void {
    this.driverSelectionChanged = true;
  }

  get isFcl(): boolean {
    return this.data.clientOrder.serviceType === 'FCL';
  }
  addFclRow(cargoTypeId = 0, detail?: any): void {
    this.fclRows.push(
      this.fb.nonNullable.group({
        cargoTypeId: [cargoTypeId, [Validators.required, Validators.min(1)]],
        containerNumber: [detail?.containerNumber ?? ''],
        cubicMeters: [
          detail?.cubicMeters ?? (null as number | null),
          Validators.min(0),
        ],
        returnDueDate: [detail?.returnDueDate ?? ''],
        memo: [detail?.memo ?? ''],
      }),
    );
  }
  removeFclRow(index: number): void {
    this.fclRows.removeAt(index);
    this.refreshRatePreviews();
  }
  addLclRow(packages = 0, detail?: any): void {
    this.lclRows.push(
      this.fb.nonNullable.group({
        packages: [packages, [Validators.required, Validators.min(0)]],
        weightKg: [
          detail?.weightKg ?? (null as number | null),
          Validators.min(0),
        ],
        cubicMeters: [
          detail?.cubicMeters ?? (null as number | null),
          Validators.min(0),
        ],
      }),
    );
  }
  removeLclRow(index: number): void {
    this.lclRows.removeAt(index);
    this.refreshRatePreviews();
  }

  private refreshRatePreviews(): void {
    if (
      this.loading ||
      !this.common.controls.originLocationId.value ||
      !this.common.controls.destinationLocationId.value
    ) {
      this.fclRatePreviews = this.fclRows.controls.map(() => ({
        loading: false,
        result: null,
        error: null,
      }));
      this.lclRatePreviews = this.lclRows.controls.map(() => ({
        loading: false,
        result: null,
        error: null,
      }));
      return;
    }

    const version = ++this.rateRequestVersion;
    this.fclRatePreviews = this.fclRows.controls.map(() => ({
      loading: true,
      result: null,
      error: null,
    }));
    this.lclRatePreviews = this.lclRows.controls.map(() => ({
      loading: true,
      result: null,
      error: null,
    }));
    const originId = this.common.controls.originLocationId.value;
    const destinationId = this.common.controls.destinationLocationId.value;

    const serviceDate =
      this.common.controls.scheduledDate.value || this.localDate();
    forkJoin({
      origin: this.locationsApi.zoneHistory(originId),
      destination: this.locationsApi.zoneHistory(destinationId),
    }).subscribe({
      next: (histories) => {
        if (version !== this.rateRequestVersion) return;
        const isEffectiveOnDate = (assignment: {
          startAt: string;
          endAt?: string | null;
        }) => {
          const date = serviceDate.slice(0, 10);
          const startDate = assignment.startAt.slice(0, 10);
          const endDate = assignment.endAt?.slice(0, 10);
          return startDate <= date && (!endDate || endDate >= date);
        };
        const originZone = histories.origin.find(isEffectiveOnDate);
        const destinationZone = histories.destination.find(isEffectiveOnDate);
        // La zona de destino determina la tarifa; el origen es un criterio opcional.
        if (!destinationZone) {
          const message = `El destino no tiene una zona asignada para ${serviceDate}.`;
          this.fclRatePreviews = this.fclRows.controls.map(() => ({
            loading: false,
            result: null,
            error: message,
          }));
          this.lclRatePreviews = this.lclRows.controls.map(() => ({
            loading: false,
            result: null,
            error: message,
          }));
          return;
        }

        const fclRequests = (this.fclRows.getRawValue() as FclRowValue[]).map(
          (row) => ({
            rateType: 'TRANSPORTE',
            serviceId: null,
            clientId: this.data.clientOrder.clientId,
            destinationZoneId: destinationZone!.zoneId,
            originZoneId: originZone?.zoneId ?? null,
            operationType: null,
            cargoTypeId: Number(row.cargoTypeId) || null,
            weightKg: null,
            volumeM3: row.cubicMeters,
            serviceDate,
          }),
        );
        const lclRequests = (this.lclRows.getRawValue() as LclRowValue[]).map(
          (row) => ({
            rateType: 'TRANSPORTE',
            serviceId: null,
            clientId: this.data.clientOrder.clientId,
            destinationZoneId: destinationZone!.zoneId,
            originZoneId: originZone?.zoneId ?? null,
            operationType: null,
            cargoTypeId: this.lclCargoTypeId,
            weightKg: row.weightKg,
            volumeM3: row.cubicMeters,
            serviceDate,
          }),
        );

        forkJoin([
          ...fclRequests.map((request) =>
            this.ratesApi.quote(request).pipe(catchError(() => of(null))),
          ),
          ...lclRequests.map((request) =>
            this.ratesApi.quote(request).pipe(catchError(() => of(null))),
          ),
        ]).subscribe((results) => {
          if (version !== this.rateRequestVersion) return;
          const fclResults = results.slice(
            0,
            fclRequests.length,
          ) as Array<RateQuoteResponse | null>;
          const lclResults = results.slice(
            fclRequests.length,
          ) as Array<RateQuoteResponse | null>;
          this.fclRatePreviews = fclResults.map((result) => ({
            loading: false,
            result,
            error: result
              ? null
              : 'No se pudo consultar la tarifa. Verifica el permiso de consulta de tarifas.',
          }));
          this.lclRatePreviews = lclResults.map((result) => ({
            loading: false,
            result,
            error: result
              ? null
              : 'No se pudo consultar la tarifa. Verifica el permiso de consulta de tarifas.',
          }));
        });
      },
      error: () => {
        if (version !== this.rateRequestVersion) return;
        const message =
          'No se pudo consultar el historial de zonas del origen y destino.';
        this.fclRatePreviews = this.fclRows.controls.map(() => ({
          loading: false,
          result: null,
          error: message,
        }));
        this.lclRatePreviews = this.lclRows.controls.map(() => ({
          loading: false,
          result: null,
          error: message,
        }));
      },
    });
  }

  private localDate(): string {
    const now = new Date();
    const offset = now.getTimezoneOffset();
    return new Date(now.getTime() - offset * 60000).toISOString().slice(0, 10);
  }

  save(): void {
    if (this.saving || this.loading) return;
    if (
      this.common.invalid ||
      (this.isFcl
        ? !this.fclRows.length || this.fclRows.invalid
        : !this.lclRows.length || this.lclRows.invalid)
    ) {
      this.common.markAllAsTouched();
      this.fclRows.markAllAsTouched();
      this.lclRows.markAllAsTouched();
      return;
    }
    const c = this.common.getRawValue();

    const requests: InternalServiceOrderRequest[] = this.isFcl
      ? (this.fclRows.getRawValue() as FclRowValue[]).map((row) => ({
          ...this.baseRequest(),
          fclDetail: {
            cargoTypeId: Number(row.cargoTypeId),
            containerNumber: row.containerNumber.trim() || null,
            cubicMeters: row.cubicMeters,
            emptyWarehouseLocationId: null,
            returnDueDate: row.returnDueDate || null,
            memo: row.memo.trim() || null,
          },
          lclDetail: null,
        }))
      : (this.lclRows.getRawValue() as LclRowValue[]).map((row) => ({
          ...this.baseRequest(),
          fclDetail: null,
          lclDetail: {
            packages: row.packages,
            weightKg: row.weightKg,
            cubicMeters: row.cubicMeters,
          },
        }));
    this.saving = true;
    this.errorMessage = '';
    if (this.editing && this.data.order) {
      this.api
        .updateInternalServiceOrder(this.data.order.id, requests[0])
        .subscribe({
          next: (updated) => this.ref.close(updated),
          error: (err) => {
            console.error(err);
            this.saving = false;
            this.errorMessage =
              err.error?.message ||
              err.error?.detail ||
              'No se pudo actualizar la O/S interna.';
          },
        });
      return;
    }
    this.api.createInternalServiceOrders(requests).subscribe({
      next: (created) => this.ref.close(created),
      error: (err) => {
        console.error(err);
        this.saving = false;
        this.errorMessage =
          err.error?.message ||
          err.error?.detail ||
          'No se pudieron generar las O/S internas. No se guardó ninguna; revisa la distribución e inténtalo nuevamente.';
      },
    });
  }

  private baseRequest(): InternalServiceOrderRequest {
    const c = this.common.getRawValue();
    const order = this.data.clientOrder;
    return {
      clientId: order.clientId,
      clientServiceOrderId: order.id,
      clientOrderNumber: order.clientOrderNumber,
      serviceType: order.serviceType,
      reference: order.reference,
      originLocationId: c.originLocationId,
      destinationLocationId: c.destinationLocationId,
      providerId: this.data.order?.providerId ?? null,
      scheduledDate: c.scheduledDate || null,
      statusId: c.statusId || null,
      billingStatus: this.data.order?.billingStatus ?? 'PENDIENTE',
      observations: c.observations.trim() || order.observation,
      vehicleId: c.vehicleId || null,
      driverId: c.driverId || null,
      fclDetail: null,
      lclDetail: null,
      scheduleReason: this.editing
        ? 'Edición de O/S interna'
        : c.scheduledDate
          ? 'Programación inicial al crear O/S interna'
          : null,
    };
  }

  cancel(): void {
    this.ref.close();
  }
}
