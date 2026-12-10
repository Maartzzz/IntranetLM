import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CicEvento, CicEventoRequest } from '../models/cic-evento.models';

@Injectable({ providedIn: 'root' })
export class CicEventoService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/cic';

  getPublicados(): Observable<CicEvento[]> {
    return this.http.get<CicEvento[]>(`${this.apiUrl}/eventos`);
  }

  getAdmin(): Observable<CicEvento[]> {
    return this.http.get<CicEvento[]>(`${this.apiUrl}/admin/eventos`);
  }

  crear(evento: CicEventoRequest): Observable<CicEvento> {
    return this.http.post<CicEvento>(`${this.apiUrl}/admin/eventos`, evento);
  }

  actualizar(id: number, evento: CicEventoRequest): Observable<CicEvento> {
    return this.http.put<CicEvento>(`${this.apiUrl}/admin/eventos/${id}`, evento);
  }

  cambiarEstado(id: number, estado: 'BORRADOR' | 'PUBLICADO' | 'ARCHIVADO'): Observable<CicEvento> {
    return this.http.patch<CicEvento>(`${this.apiUrl}/admin/eventos/${id}/estado`, { estado });
  }
}
