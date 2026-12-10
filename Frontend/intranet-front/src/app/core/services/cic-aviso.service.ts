import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CicAviso } from '../models/cic-aviso.models';

@Injectable({ providedIn: 'root' })
export class CicAvisoService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/cic';

  getPublicados(): Observable<CicAviso[]> {
    return this.http.get<CicAviso[]>(`${this.apiUrl}/avisos`);
  }

  getAdmin(): Observable<CicAviso[]> {
    return this.http.get<CicAviso[]>(`${this.apiUrl}/admin/avisos`);
  }

  crear(aviso: {
    titulo: string;
    resumen: string;
    contenido: string;
    prioridad: string;
    vigenteDesde: string | null;
    vigenteHasta: string | null;
  }): Observable<CicAviso> {
    return this.http.post<CicAviso>(`${this.apiUrl}/admin/avisos`, aviso);
  }

  crearSoloImagen(imagen: File, vigenteDesde: string | null, vigenteHasta: string | null): Observable<CicAviso> {
    const formData = new FormData();
    formData.append('imagen', imagen);
    if (vigenteDesde) formData.append('vigenteDesde', vigenteDesde);
    if (vigenteHasta) formData.append('vigenteHasta', vigenteHasta);
    return this.http.post<CicAviso>(`${this.apiUrl}/admin/avisos/imagen`, formData);
  }

  getImagen(id: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/avisos/${id}/imagen`, { responseType: 'blob' });
  }

  cambiarEstado(id: number, estado: 'BORRADOR' | 'PUBLICADO' | 'ARCHIVADO'): Observable<CicAviso> {
    return this.http.patch<CicAviso>(`${this.apiUrl}/admin/avisos/${id}/estado`, { estado });
  }
}
