import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CicInduccion, CicInduccionMiRegistro, CicInduccionReporte, CicInduccionEstado } from '../models/cic-induccion.models';

@Injectable({ providedIn: 'root' })
export class CicInduccionService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/cic';

  getPublicados(): Observable<CicInduccion[]> {
    return this.http.get<CicInduccion[]>(`${this.apiUrl}/inducciones`);
  }
  getAdmin(): Observable<CicInduccion[]> {
    return this.http.get<CicInduccion[]>(`${this.apiUrl}/admin/inducciones`);
  }
  crear(titulo: string, descripcion: string, archivo: File): Observable<CicInduccion> {
    const data = new FormData();
    data.append('titulo', titulo);
    data.append('descripcion', descripcion);
    data.append('archivo', archivo);
    return this.http.post<CicInduccion>(`${this.apiUrl}/admin/inducciones`, data);
  }
  actualizar(id: number, titulo: string, descripcion: string): Observable<CicInduccion> {
    return this.http.put<CicInduccion>(`${this.apiUrl}/admin/inducciones/${id}`, { titulo, descripcion });
  }
  cambiarEstado(id: number, estado: CicInduccionEstado): Observable<CicInduccion> {
    return this.http.patch<CicInduccion>(`${this.apiUrl}/admin/inducciones/${id}/estado`, { estado });
  }
  getMiRegistro(id: number): Observable<CicInduccionMiRegistro> {
    return this.http.get<CicInduccionMiRegistro>(`${this.apiUrl}/inducciones/${id}/mi-registro`);
  }
  marcarRevisada(id: number): Observable<CicInduccionMiRegistro> {
    return this.http.post<CicInduccionMiRegistro>(`${this.apiUrl}/inducciones/${id}/revisada`, {});
  }
  actualizarProgreso(id: number, duracionSegundos: number, segundosVisualizados: number): Observable<CicInduccionMiRegistro> {
    return this.http.put<CicInduccionMiRegistro>(`${this.apiUrl}/inducciones/${id}/progreso`, { duracionSegundos, segundosVisualizados });
  }
  getReporte(id: number): Observable<CicInduccionReporte[]> {
    return this.http.get<CicInduccionReporte[]>(`${this.apiUrl}/admin/inducciones/${id}/reporte`);
  }
  getVideo(id: number): Observable<Blob> { return this.http.get(`${this.apiUrl}/inducciones/${id}/video`, { responseType: 'blob' }); }
}
