import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { CicCategoria } from '../../../core/models/cic-categoria.models';
import { CicCategoriaService } from '../../../core/services/cic-categoria.service';
import { AuthService } from '../../../core/auth/auth.service';
import { CicAviso } from '../../../core/models/cic-aviso.models';
import { CicAvisoService } from '../../../core/services/cic-aviso.service';
import { CicEvento } from '../../../core/models/cic-evento.models';
import { CicEventoService } from '../../../core/services/cic-evento.service';

interface CicCalendarDay {
  date: Date;
  inMonth: boolean;
  isToday: boolean;
  events: CicEvento[];
}

@Component({
  selector: 'app-cic-category',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './cic-category.component.html',
  styleUrl: './cic-category.component.scss',
})
export class CicCategoryComponent implements OnInit, OnDestroy {
  private readonly categoriaService = inject(CicCategoriaService);
  private readonly router = inject(Router);
  private readonly authService = inject(AuthService);
  private readonly avisoService = inject(CicAvisoService);
  private readonly eventoService = inject(CicEventoService);

  categorias: CicCategoria[] = [];
  avisos: CicAviso[] = [];
  private readonly imagenesAviso = new Map<number, string>();
  indiceAvisoActual = 0;
  eventos: CicEvento[] = [];
  cargando = true;
  error = '';
  mesCalendario = new Date(new Date().getFullYear(), new Date().getMonth(), 1);
  mostrarTodosEventos = false;

  private readonly descripciones: Record<string, string> = {
    Operaciones: 'Procedimientos y documentación operativa.',
    'Seguridad y salud': 'Prevención de riesgos y seguridad laboral.',
    'Políticas y reglamentos': 'Normas y disposiciones internas.',
    Administración: 'Información y documentos administrativos.',
    'Información institucional': 'Información general de la empresa.',
    'Formatos y fichas': 'Plantillas, formatos y fichas descargables.',
  };

  ngOnInit(): void {
    this.avisoService.getPublicados().subscribe({
      next: (avisos) => {
        this.avisos = avisos;
        this.indiceAvisoActual = 0;
        avisos.filter(aviso => !!aviso.imagenUrl).forEach(aviso => {
          this.avisoService.getImagen(aviso.id).subscribe({
            next: blob => this.imagenesAviso.set(aviso.id, URL.createObjectURL(blob)),
          });
        });
      },
      error: () => (this.avisos = []),
    });
    this.eventoService.getPublicados().subscribe({
      next: (eventos) => (this.eventos = eventos),
      error: () => (this.eventos = []),
    });
    this.categoriaService.getCategorias().subscribe({
      next: (categorias) => {
        this.categorias = categorias;
        this.cargando = false;
      },
      error: () => {
        this.error = 'No se pudieron cargar las categorías.';
        this.cargando = false;
      },
    });
  }
  irASeccion(id: string): void {
    const seccion = document.getElementById(id);
    if (!seccion) return;

    seccion.scrollIntoView({ behavior: 'smooth', block: 'start' });
    seccion.focus({ preventScroll: true });
  }

  imagenAvisoUrl(id: number): string | null {
    return this.imagenesAviso.get(id) ?? null;
  }

  ngOnDestroy(): void {
    this.imagenesAviso.forEach(url => URL.revokeObjectURL(url));
    this.imagenesAviso.clear();
  }

  get avisoActual(): CicAviso | null {
    return this.avisos[this.indiceAvisoActual] ?? null;
  }

  cambiarAviso(delta: number): void {
    if (this.avisos.length < 2) return;
    this.indiceAvisoActual =
      (this.indiceAvisoActual + delta + this.avisos.length) % this.avisos.length;
  }

  irAAviso(indice: number): void {
    if (indice < 0 || indice >= this.avisos.length) return;
    this.indiceAvisoActual = indice;
  }

  get canManageCategories(): boolean {
    return this.authService.hasAnyPermission(
      'CIC.CATEGORIES.CREATE',
      'CIC.CATEGORIES.EDIT',
      'CIC.CATEGORIES.DELETE',
      'CIC.NEWS.CREATE',
      'CIC.NEWS.EDIT',
      'CIC.EVENTS.CREATE',
      'CIC.EVENTS.EDIT',
      'CIC.INDUCTIONS.CREATE',
      'CIC.INDUCTIONS.EDIT',
    );
  }

  obtenerDescripcion(nombre: string): string {
    return (
      this.descripciones[nombre] ??
      'Consulta los documentos disponibles en esta categoría.'
    );
  }

  get tituloMesCalendario(): string {
    return this.mesCalendario.toLocaleDateString('es-PE', {
      month: 'long',
      year: 'numeric',
    });
  }

  get diasCalendario(): CicCalendarDay[] {
    const inicioMes = new Date(
      this.mesCalendario.getFullYear(),
      this.mesCalendario.getMonth(),
      1,
    );
    const desplazamiento = (inicioMes.getDay() + 6) % 7;
    const inicioGrilla = new Date(inicioMes);
    inicioGrilla.setDate(inicioMes.getDate() - desplazamiento);
    const hoy = new Date();
    hoy.setHours(0, 0, 0, 0);

    return Array.from({ length: 42 }, (_, indice) => {
      const fecha = new Date(inicioGrilla);
      fecha.setDate(inicioGrilla.getDate() + indice);
      const clave = this.claveFecha(fecha);
      return {
        date: fecha,
        inMonth: fecha.getMonth() === this.mesCalendario.getMonth(),
        isToday: fecha.getTime() === hoy.getTime(),
        events: this.eventos.filter(
          (evento) => this.claveFecha(new Date(evento.fechaInicio)) === clave,
        ),
      };
    });
  }

  get eventosDelMes(): CicEvento[] {
    return this.eventos
      .filter((evento) => {
        const fecha = new Date(evento.fechaInicio);
        return (
          fecha.getFullYear() === this.mesCalendario.getFullYear() &&
          fecha.getMonth() === this.mesCalendario.getMonth()
        );
      })
      .sort(
        (a, b) =>
          new Date(a.fechaInicio).getTime() - new Date(b.fechaInicio).getTime(),
      );
  }

  get eventosVisibles(): CicEvento[] {
    return this.mostrarTodosEventos
      ? this.eventosDelMes
      : this.eventosDelMes.slice(0, 3);
  }

  cambiarMes(delta: number): void {
    this.mesCalendario = new Date(
      this.mesCalendario.getFullYear(),
      this.mesCalendario.getMonth() + delta,
      1,
    );
    this.mostrarTodosEventos = false;
  }

  claveFecha(fecha: Date): string {
    return `${fecha.getFullYear()}-${fecha.getMonth()}-${fecha.getDate()}`;
  }

  claseEventoDia(dia: CicCalendarDay): string {
    if (!dia.events.length) return '';
    return dia.events.length > 1 ? 'has-event multiple-events' : 'has-event';
  }

  etiquetaFechaEvento(fecha: string): string {
    return new Date(fecha).toLocaleDateString('es-PE', {
      weekday: 'long',
      day: '2-digit',
    });
  }

  formatearFecha(fecha: string): string {
    return new Date(fecha).toLocaleString('es-PE', {
      dateStyle: 'medium',
      timeStyle: 'short',
    });
  }

  abrirCategoria(categoria: CicCategoria): void {
    this.router.navigate(['/cic/category', categoria.id]);
  }

  trackById(_: number, categoria: CicCategoria): number {
    return categoria.id;
  }

  irAAdministrarCategorias(): void {
    if (!this.canManageCategories) return;
    this.router.navigate(['/cic/admin']);
  }
}
