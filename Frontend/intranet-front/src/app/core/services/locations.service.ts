import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ClientLocation, ClientSubclient, ClientSubclientLocation, ClientSubclientLocationRequest, Location, LocationRequest, LocationSaveResponse, OperationalZone, OperationalZoneRequest, LocationZoneAssignment, LocationZoneAssignmentRequest } from '../models/locations.models';

@Injectable({ providedIn: 'root' })
export class LocationsService {
  private readonly http = inject(HttpClient);
  private readonly locationsUrl = '/api/locations';
  listZones(): Observable<OperationalZone[]> { return this.http.get<OperationalZone[]>('/api/operational-zones'); }
  listAllZones(): Observable<OperationalZone[]> { return this.http.get<OperationalZone[]>('/api/operational-zones/admin'); }
  createZone(request: OperationalZoneRequest): Observable<OperationalZone> { return this.http.post<OperationalZone>('/api/operational-zones', request); }
  updateZone(id: number, request: OperationalZoneRequest): Observable<OperationalZone> { return this.http.put<OperationalZone>(`/api/operational-zones/${id}`, request); }
  changeZoneStatus(id: number, active: boolean): Observable<OperationalZone> { return this.http.patch<OperationalZone>(`/api/operational-zones/${id}/status`, { active }); }
  currentZone(locationId: number): Observable<LocationZoneAssignment | null> { return this.http.get<LocationZoneAssignment | null>(`/api/locations/${locationId}/zone`); }
  zoneHistory(locationId: number): Observable<LocationZoneAssignment[]> { return this.http.get<LocationZoneAssignment[]>(`/api/locations/${locationId}/zone/history`); }
  assignZone(locationId: number, request: LocationZoneAssignmentRequest): Observable<LocationZoneAssignment> { return this.http.post<LocationZoneAssignment>(`/api/locations/${locationId}/zone`, request); }
  listActive(): Observable<Location[]> { return this.http.get<Location[]>(this.locationsUrl); }
  listClientLocations(clientId: number): Observable<ClientLocation[]> { return this.http.get<ClientLocation[]>(`/api/clients/${clientId}/locations`); }
  listAll(): Observable<Location[]> { return this.http.get<Location[]>(`${this.locationsUrl}/admin`); }
  create(request: LocationRequest): Observable<LocationSaveResponse> { return this.http.post<LocationSaveResponse>(this.locationsUrl, request); }
  update(id: number, request: LocationRequest): Observable<Location> { return this.http.put<Location>(`${this.locationsUrl}/${id}`, request); }
  changeStatus(id: number, active: boolean): Observable<Location> { return this.http.patch<Location>(`${this.locationsUrl}/${id}/status`, { active }); }
  addSubclient(clientId: number, subclientId: number): Observable<ClientSubclient> {
    return this.http.post<ClientSubclient>(`/api/clients/${clientId}/subclients`, { subclientId });
  }
  changeRelationStatus(relationId: number, active: boolean): Observable<ClientSubclient> {
    return this.http.patch<ClientSubclient>(`/api/client-subclients/${relationId}/status`, { active });
  }
  listAllClientSubclients(clientId: number): Observable<ClientSubclient[]> {
    return this.http.get<ClientSubclient[]>(`/api/clients/${clientId}/subclients/admin`);
  }
  listClientSubclients(clientId: number): Observable<ClientSubclient[]> {
    return this.http.get<ClientSubclient[]>(`/api/clients/${clientId}/subclients`);
  }
  listAllRelationLocations(relationId: number): Observable<ClientSubclientLocation[]> {
    return this.http.get<ClientSubclientLocation[]>(`/api/client-subclients/${relationId}/locations/admin`);
  }
  listRelationLocations(relationId: number): Observable<ClientSubclientLocation[]> {
    return this.http.get<ClientSubclientLocation[]>(`/api/client-subclients/${relationId}/locations`);
  }
  addRelationLocation(relationId: number, request: ClientSubclientLocationRequest): Observable<ClientSubclientLocation> {
    return this.http.post<ClientSubclientLocation>(`/api/client-subclients/${relationId}/locations`, request);
  }
  updateRelationLocation(id: number, request: ClientSubclientLocationRequest): Observable<ClientSubclientLocation> {
    return this.http.put<ClientSubclientLocation>(`/api/client-subclient-locations/${id}`, request);
  }
  changeRelationLocationStatus(id: number, active: boolean): Observable<ClientSubclientLocation> {
    return this.http.patch<ClientSubclientLocation>(`/api/client-subclient-locations/${id}/status`, { active });
  }
}
