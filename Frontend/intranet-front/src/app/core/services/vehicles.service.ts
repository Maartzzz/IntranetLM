import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export type VehicleType = 'FURGON' | 'PICKUP' | 'TRACTO' | 'CARRETA';

export interface FleetVehicle {
  id: number;
  plate: string;
  type: VehicleType;
  brand: string | null;
  model: string | null;
  capacityDescription: string | null;
  active: boolean;
  observations: string | null;
  currentTrailerId?: number | null;
  currentTrailerPlate?: string | null;
  currentTractorId?: number | null;
  currentTractorPlate?: string | null;
}

export interface VehicleRequest {
  plate: string;
  type: VehicleType;
  brand: string | null;
  model: string | null;
  capacityDescription: string | null;
  active: boolean;
  observations: string | null;
}

export interface VehicleCoupling {
  id: number;
  tractorId: number;
  tractorPlate: string;
  trailerId: number;
  trailerPlate: string;
  startAt: string;
  endAt: string | null;
  reason: string;
  observations: string | null;
}

export interface VehicleCouplingRequest {
  tractorId: number;
  trailerId: number;
  startAt: string;
  reason: string;
  observations: string | null;
}

export interface DriverOption {
  id: number;
  username: string;
  fullName: string;
  licenseNumber: string;
}

export interface DriverVehicleAssignment {
  id: number;
  driverId: number;
  driverUsername: string;
  driverName: string;
  vehicleId: number;
  vehiclePlate: string;
  vehicleType: string;
  startAt: string;
  endAt: string | null;
  reason: string;
  observations: string | null;
  habitual: boolean;
  warnings: string[];
}

export interface DriverVehicleAssignmentRequest {
  driverId: number;
  vehicleId: number;
  startAt: string;
  reason: 'ASIGNACION' | 'TURNO' | 'REASIGNACION' | 'REEMPLAZO' | 'OTRO';
  observations: string | null;
  habitual: boolean;
}

@Injectable({ providedIn: 'root' })
export class VehiclesService {
  private readonly http = inject(HttpClient);
  private readonly vehiclesUrl = '/api/vehicles';
  private readonly assignmentsUrl = '/api/vehicle-driver-assignments';

  listAll(): Observable<FleetVehicle[]> {
    return this.http.get<FleetVehicle[]>(this.vehiclesUrl);
  }

  listActive(): Observable<FleetVehicle[]> {
    return this.http.get<FleetVehicle[]>(this.vehiclesUrl, {
      params: new HttpParams().set('activeOnly', true)
    });
  }

  createVehicle(request: VehicleRequest): Observable<FleetVehicle> {
    return this.http.post<FleetVehicle>(this.vehiclesUrl, request);
  }

  updateVehicle(id: number, request: VehicleRequest): Observable<FleetVehicle> {
    return this.http.put<FleetVehicle>(`${this.vehiclesUrl}/${id}`, request);
  }

  getCouplingHistory(): Observable<VehicleCoupling[]> {
    return this.http.get<VehicleCoupling[]>(`${this.vehiclesUrl}/couplings`);
  }

  createCoupling(request: VehicleCouplingRequest): Observable<VehicleCoupling> {
    return this.http.post<VehicleCoupling>(`${this.vehiclesUrl}/couplings`, request);
  }

  getDrivers(): Observable<DriverOption[]> {
    return this.http.get<DriverOption[]>(`${this.assignmentsUrl}/drivers`);
  }

  getAssignments(activeOnly = false): Observable<DriverVehicleAssignment[]> {
    return this.http.get<DriverVehicleAssignment[]>(this.assignmentsUrl, {
      params: new HttpParams().set('activeOnly', activeOnly)
    });
  }

  getHabitualDriver(vehicleId: number): Observable<DriverOption | null> {
    return this.http.get<DriverOption | null>(`${this.assignmentsUrl}/vehicles/${vehicleId}/habitual`);
  }

  createAssignment(request: DriverVehicleAssignmentRequest): Observable<DriverVehicleAssignment> {
    return this.http.post<DriverVehicleAssignment>(this.assignmentsUrl, request);
  }

  markHabitual(id: number): Observable<DriverVehicleAssignment> {
    return this.http.patch<DriverVehicleAssignment>(`${this.assignmentsUrl}/${id}/habitual`, {});
  }

  closeAssignment(id: number): Observable<DriverVehicleAssignment> {
    return this.http.patch<DriverVehicleAssignment>(`${this.assignmentsUrl}/${id}/close`, {});
  }
}
