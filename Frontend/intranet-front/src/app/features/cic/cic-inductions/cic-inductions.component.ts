import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { Router } from '@angular/router';
import {
  CicInduccion,
  CicInduccionMiRegistro,
} from '../../../core/models/cic-induccion.models';
import { CicInduccionService } from '../../../core/services/cic-induccion.service';

@Component({
  selector: 'app-cic-inductions',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './cic-inductions.component.html',
  styleUrl: './cic-inductions.component.scss',
})
export class CicInductionsComponent implements OnInit, OnDestroy {
  private readonly service = inject(CicInduccionService);
  private readonly router = inject(Router);
  inducciones: CicInduccion[] = [];
  seleccionada: CicInduccion | null = null;
  registro: CicInduccionMiRegistro | null = null;
  cargando = true;
  error = '';
  guardandoProgreso = false;
  private ultimoEnvio = 0;
  private objectUrl: string | null = null;
  videoSrc: string | null = null;

  ngOnInit(): void {
    this.service.getPublicados().subscribe({
      next: (items) => {
        this.inducciones = items;
        this.cargando = false;
        if (items.length) this.seleccionar(items[0]);
      },
      error: (err) => {
        this.error =
          err.error?.message || 'No se pudieron cargar las inducciones.';
        this.cargando = false;
      },
    });
  }
  ngOnDestroy(): void {
    if (this.objectUrl) URL.revokeObjectURL(this.objectUrl);
  }
  seleccionar(item: CicInduccion): void {
    this.seleccionada = item;
    this.registro = null;
    this.ultimoEnvio = 0;
    if (this.objectUrl) URL.revokeObjectURL(this.objectUrl);
    this.objectUrl = null;
    this.videoSrc = null;
    this.service.getVideo(item.id).subscribe({
      next: (blob) => {
        this.objectUrl = URL.createObjectURL(blob);
        this.videoSrc = this.objectUrl;
      },
      error: (err) =>
        (this.error = err.error?.message || 'No se pudo cargar el video.'),
    });
    this.service.getMiRegistro(item.id).subscribe({
      next: (r) => (this.registro = r),
      error: () => (this.registro = null),
    });
  }
  alActualizarVideo(video: HTMLVideoElement): void {
    if (
      !this.seleccionada ||
      !Number.isFinite(video.duration) ||
      video.duration <= 0
    )
      return;
    const ahora = Date.now();
    if (ahora - this.ultimoEnvio < 10000 && video.currentTime < video.duration)
      return;
    this.ultimoEnvio = ahora;
    this.guardandoProgreso = true;
    this.service
      .actualizarProgreso(
        this.seleccionada.id,
        Math.floor(video.duration),
        Math.floor(video.currentTime),
      )
      .subscribe({
        next: (r) => {
          this.registro = r;
          this.guardandoProgreso = false;
        },
        error: () => (this.guardandoProgreso = false),
      });
  }
  marcarRevisada(): void {
    if (!this.seleccionada) return;
    this.service.marcarRevisada(this.seleccionada.id).subscribe({
      next: (r) => (this.registro = r),
      error: (err) =>
        (this.error =
          err.error?.message || 'No se pudo registrar la revisión.'),
    });
  }
  volver(): void {
    this.router.navigate(['/cic']);
  }
  porcentaje(item: CicInduccion): number {
    if (this.seleccionada?.id !== item.id || !this.registro?.duracionSegundos)
      return 0;
    return Math.min(
      100,
      Math.round(
        (this.registro.segundosVisualizados / this.registro.duracionSegundos) *
          100,
      ),
    );
  }
}
