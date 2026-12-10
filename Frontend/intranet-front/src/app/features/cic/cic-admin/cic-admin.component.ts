import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';

import { CicCategoria } from '../../../core/models/cic-categoria.models';
import { CicDocumento } from '../../../core/models/cic-documento.models';
import { CicCategoriaService } from '../../../core/services/cic-categoria.service';
import { CicDocumentoService } from '../../../core/services/cic-documento.service';
import { CicAviso } from '../../../core/models/cic-aviso.models';
import { CicAvisoService } from '../../../core/services/cic-aviso.service';
import { CicEvento, CicEventoRequest } from '../../../core/models/cic-evento.models';
import { CicEventoService } from '../../../core/services/cic-evento.service';
import { AuthService } from '../../../core/auth/auth.service';
import { CicInduccion, CicInduccionEstado, CicInduccionReporte } from '../../../core/models/cic-induccion.models';
import { CicInduccionService } from '../../../core/services/cic-induccion.service';

@Component({
  selector: 'app-cic-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './cic-admin.component.html',
  styleUrl: './cic-admin.component.scss'
})
export class CicAdminComponent implements OnInit {

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly categoriaService = inject(CicCategoriaService);
  private readonly documentoService = inject(CicDocumentoService);
  private readonly avisoService = inject(CicAvisoService);
  private readonly eventoService = inject(CicEventoService);
  private readonly authService = inject(AuthService);
  private readonly induccionService = inject(CicInduccionService);

  categorias: CicCategoria[] = [];
  documentos: CicDocumento[] = [];

  seccion: 'categorias' | 'documentos' | 'avisos' | 'eventos' | 'inducciones' = 'documentos';
  inducciones: CicInduccion[] = [];
  induccionTitulo = '';
  induccionDescripcion = '';
  induccionArchivo: File | null = null;
  induccionEditandoId: number | null = null;
  reporteInduccion: CicInduccionReporte[] = [];
  reporteInduccionId: number | null = null;
  avisos: CicAviso[] = [];
  tipoAviso: 'TEXTO' | 'IMAGEN' = 'TEXTO';
  imagenAvisoSeleccionada: File | null = null;
  previewImagenAviso: string | null = null;
  tituloAviso = '';
  resumenAviso = '';
  contenidoAviso = '';
  prioridadAviso: 'NORMAL' | 'IMPORTANTE' | 'URGENTE' = 'NORMAL';
  vigenteDesdeAviso = '';
  vigenteHastaAviso = '';

  eventos: CicEvento[] = [];
  eventoEditandoId: number | null = null;
  tituloEvento = '';
  descripcionEvento = '';
  fechaInicioEvento = '';
  fechaFinEvento = '';
  ubicacionEvento = '';
  urlEvento = '';
  categoriaFiltro: number | null = null;

  nombreCategoria = '';
  descripcionCategoria = '';
  categoriaEditandoId: number | null = null;

  tituloDocumento = '';
  descripcionDocumento = '';
  categoriaDocumentoId: number | null = null;
  archivoSeleccionado: File | null = null;

  guardando = false;
  cargando = true;
  mensaje = '';
  error = '';

  get canViewInductions(): boolean { return this.authService.hasPermission('CIC.INDUCTIONS.VIEW'); }
  get canCreateInductions(): boolean { return this.authService.hasPermission('CIC.INDUCTIONS.CREATE'); }
  get canEditInductions(): boolean { return this.authService.hasPermission('CIC.INDUCTIONS.EDIT'); }

  get canCreateEvents(): boolean {
    return this.authService.hasPermission('CIC.EVENTS.CREATE');
  }

  get canEditEvents(): boolean {
    return this.authService.hasPermission('CIC.EVENTS.EDIT');
  }

  get canCreateNews(): boolean {
    return this.authService.hasPermission('CIC.NEWS.CREATE');
  }

  get canEditNews(): boolean {
    return this.authService.hasPermission('CIC.NEWS.EDIT');
  }

  get canCreateCategory(): boolean {
    return this.authService.hasPermission('CIC.CATEGORIES.CREATE');
  }

  get canEditCategory(): boolean {
    return this.authService.hasPermission('CIC.CATEGORIES.EDIT');
  }

  get canChangeCategoryStatus(): boolean {
    return this.authService.hasPermission('CIC.CATEGORIES.DELETE');
  }

  get canCreateDocument(): boolean {
    return this.authService.hasPermission('CIC.DOCUMENTS.CREATE');
  }

  get canEditDocument(): boolean {
    return this.authService.hasPermission('CIC.DOCUMENTS.EDIT');
  }

  ngOnInit(): void {
    const categoriaId = Number(
      this.route.snapshot.queryParamMap.get('categoriaId')
    );

    if (Number.isInteger(categoriaId) && categoriaId > 0) {
      this.categoriaDocumentoId = categoriaId;
      this.categoriaFiltro = categoriaId;
      this.seccion = 'documentos';
    }

    this.cargarCategorias();
    this.cargarDocumentos();
    this.cargarAvisos();
    this.cargarEventos();
    if (this.canViewInductions) this.cargarInducciones();
  }

  cargarCategorias(): void {
    this.categoriaService.getCategoriasAdmin().subscribe({
      next: categorias => {
        this.categorias = categorias;
      },
      error: () => {
        this.error = 'No se pudieron cargar las categorías.';
      }
    });
  }

  cargarDocumentos(): void {
    this.cargando = true;

    this.documentoService.getDocumentosAdmin().subscribe({
      next: documentos => {
        this.documentos = documentos;
        this.cargando = false;
      },
      error: () => {
        this.error = 'No se pudieron cargar los documentos.';
        this.cargando = false;
      }
    });
  }

  get documentosFiltrados(): CicDocumento[] {
    return this.documentos.filter(documento =>
      this.categoriaFiltro === null ||
      documento.categoriaId === this.categoriaFiltro
    );
  }

  seleccionarSeccion(seccion: 'categorias' | 'documentos' | 'avisos' | 'eventos' | 'inducciones'): void {
    this.seccion = seccion;
    this.mensaje = '';
    this.error = '';
  }


  cargarAvisos(): void {
    this.avisoService.getAdmin().subscribe({
      next: avisos => this.avisos = avisos,
      error: () => this.error = 'No se pudieron cargar los avisos.'
    });
  }

  crearAviso(): void {
    if (!this.canCreateNews) return;
    this.mensaje = '';
    this.error = '';
    if (this.tipoAviso === 'IMAGEN') {
      if (!this.imagenAvisoSeleccionada) {
        this.error = 'Selecciona una imagen para el aviso.';
        return;
      }
      this.guardando = true;
      this.avisoService.crearSoloImagen(
        this.imagenAvisoSeleccionada,
        this.vigenteDesdeAviso || null,
        this.vigenteHastaAviso || null
      ).subscribe({
        next: () => {
          this.mensaje = 'Aviso gráfico creado como borrador.';
          this.tipoAviso = 'TEXTO';
          this.limpiarImagenAviso();
          this.vigenteDesdeAviso = '';
          this.vigenteHastaAviso = '';
          this.cargarAvisos();
          this.guardando = false;
        },
        error: err => {
          this.error = err.error?.message || 'No se pudo subir la imagen del aviso.';
          this.guardando = false;
        }
      });
      return;
    }

    if (!this.tituloAviso.trim() || !this.contenidoAviso.trim()) {
      this.error = 'El título y el contenido del aviso son obligatorios.';
      return;
    }
    this.guardando = true;
    this.avisoService.crear({
      titulo: this.tituloAviso.trim(),
      resumen: this.resumenAviso.trim(),
      contenido: this.contenidoAviso.trim(),
      prioridad: this.prioridadAviso,
      vigenteDesde: this.vigenteDesdeAviso || null,
      vigenteHasta: this.vigenteHastaAviso || null
    }).subscribe({
      next: () => {
        this.mensaje = 'Aviso creado como borrador.';
        this.tituloAviso = '';
        this.resumenAviso = '';
        this.contenidoAviso = '';
        this.prioridadAviso = 'NORMAL';
        this.tipoAviso = 'TEXTO';
        this.limpiarImagenAviso();
        this.vigenteDesdeAviso = '';
        this.vigenteHastaAviso = '';
        this.cargarAvisos();
        this.guardando = false;
      },
      error: err => {
        this.error = err.error?.message || 'No se pudo crear el aviso.';
        this.guardando = false;
      }
    });
  }

  seleccionarImagenAviso(event: Event): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0] ?? null;
    this.limpiarImagenAviso();
    if (!archivo) return;
    const formatos = ['image/jpeg', 'image/png', 'image/gif'];
    if (!formatos.includes(archivo.type)) {
      this.error = 'Formato no permitido. Selecciona JPG, PNG o GIF.';
      input.value = '';
      return;
    }
    if (archivo.size > 5 * 1024 * 1024) {
      this.error = 'La imagen no debe superar los 5 MB.';
      input.value = '';
      return;
    }
    this.imagenAvisoSeleccionada = archivo;
    this.previewImagenAviso = URL.createObjectURL(archivo);
    this.error = '';
  }

  limpiarImagenAviso(): void {
    if (this.previewImagenAviso) URL.revokeObjectURL(this.previewImagenAviso);
    this.previewImagenAviso = null;
    this.imagenAvisoSeleccionada = null;
  }

  cambiarEstadoAviso(aviso: CicAviso, estado: 'BORRADOR' | 'PUBLICADO' | 'ARCHIVADO'): void {
    if (!this.canEditNews) return;
    this.avisoService.cambiarEstado(aviso.id, estado).subscribe({
      next: () => {
        this.mensaje = 'Estado del aviso actualizado.';
        this.cargarAvisos();
      },
      error: err => this.error = err.error?.message || 'No se pudo actualizar el aviso.'
    });
  }

  cargarEventos(): void {
    this.eventoService.getAdmin().subscribe({
      next: eventos => this.eventos = eventos,
      error: () => this.error = 'No se pudieron cargar los eventos.'
    });
  }

  guardarEvento(): void {
    if (this.eventoEditandoId === null ? !this.canCreateEvents : !this.canEditEvents) return;
    this.mensaje = '';
    this.error = '';
    if (!this.tituloEvento.trim() || !this.fechaInicioEvento || !this.fechaFinEvento) {
      this.error = 'Completa el título y las fechas de inicio y fin.';
      return;
    }
    if (new Date(this.fechaFinEvento) < new Date(this.fechaInicioEvento)) {
      this.error = 'La fecha de fin no puede ser anterior a la fecha de inicio.';
      return;
    }
    const payload: CicEventoRequest = {
      titulo: this.tituloEvento.trim(),
      descripcion: this.descripcionEvento.trim(),
      fechaInicio: this.fechaInicioEvento,
      fechaFin: this.fechaFinEvento,
      ubicacion: this.ubicacionEvento.trim(),
      url: this.urlEvento.trim()
    };
    this.guardando = true;
    const request = this.eventoEditandoId === null
      ? this.eventoService.crear(payload)
      : this.eventoService.actualizar(this.eventoEditandoId, payload);
    request.subscribe({
      next: () => {
        this.mensaje = this.eventoEditandoId === null
          ? 'Evento creado como borrador.' : 'Evento actualizado correctamente.';
        this.limpiarFormularioEvento();
        this.cargarEventos();
        this.guardando = false;
      },
      error: err => {
        this.error = err.error?.message || 'No se pudo guardar el evento.';
        this.guardando = false;
      }
    });
  }

  editarEvento(evento: CicEvento): void {
    if (!this.canEditEvents) return;
    this.eventoEditandoId = evento.id;
    this.tituloEvento = evento.titulo;
    this.descripcionEvento = evento.descripcion ?? '';
    this.fechaInicioEvento = evento.fechaInicio.slice(0, 16);
    this.fechaFinEvento = evento.fechaFin.slice(0, 16);
    this.ubicacionEvento = evento.ubicacion ?? '';
    this.urlEvento = evento.url ?? '';
    this.seccion = 'eventos';
    this.mensaje = '';
    this.error = '';
  }

  limpiarFormularioEvento(): void {
    this.eventoEditandoId = null;
    this.tituloEvento = '';
    this.descripcionEvento = '';
    this.fechaInicioEvento = '';
    this.fechaFinEvento = '';
    this.ubicacionEvento = '';
    this.urlEvento = '';
  }

  cambiarEstadoEvento(evento: CicEvento, estado: 'BORRADOR' | 'PUBLICADO' | 'ARCHIVADO'): void {
    if (!this.canEditEvents) return;
    this.eventoService.cambiarEstado(evento.id, estado).subscribe({
      next: () => {
        this.mensaje = 'Estado del evento actualizado.';
        this.cargarEventos();
      },
      error: err => this.error = err.error?.message || 'No se pudo actualizar el evento.'
    });
  }

  guardarCategoria(): void {
    if (this.categoriaEditandoId === null ? !this.canCreateCategory : !this.canEditCategory) return;

    this.mensaje = '';
    this.error = '';

    if (!this.nombreCategoria.trim()) {
      this.error = 'El nombre de la categoría es obligatorio.';
      return;
    }

    this.guardando = true;

    const operacion = this.categoriaEditandoId === null
      ? this.categoriaService.createCategoria(
          this.nombreCategoria.trim(),
          this.descripcionCategoria.trim()
        )
      : this.categoriaService.updateCategoria(
          this.categoriaEditandoId,
          this.nombreCategoria.trim(),
          this.descripcionCategoria.trim()
        );

    operacion.subscribe({
      next: () => {
        this.mensaje = this.categoriaEditandoId === null
          ? 'Categoría creada correctamente.'
          : 'Categoría actualizada correctamente.';

        this.limpiarFormularioCategoria();
        this.cargarCategorias();
        this.guardando = false;
      },
      error: err => {
        this.error = err.error?.message
          || 'No se pudo guardar la categoría.';
        this.guardando = false;
      }
    });
  }

  editarCategoria(categoria: CicCategoria): void {
    if (!this.canEditCategory) return;

    this.categoriaEditandoId = categoria.id;
    this.nombreCategoria = categoria.nombre;
    this.descripcionCategoria = categoria.descripcion ?? '';
    this.mensaje = '';
    this.error = '';
    this.seccion = 'categorias';
  }

  cambiarEstadoCategoria(categoria: CicCategoria): void {
    if (!this.canChangeCategoryStatus) return;

    const nuevoEstado = !categoria.activa;

    this.categoriaService
      .toggleCategoria(categoria.id, nuevoEstado)
      .subscribe({
        next: () => {
          this.mensaje = 'Estado de categoría actualizado.';
          this.cargarCategorias();
        },
        error: () => {
          this.error = 'No se pudo cambiar el estado de la categoría.';
        }
      });
  }

  limpiarFormularioCategoria(): void {
    this.nombreCategoria = '';
    this.descripcionCategoria = '';
    this.categoriaEditandoId = null;
  }

  seleccionarArchivo(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.archivoSeleccionado = input.files?.[0] ?? null;
  }

  subirDocumento(): void {
    if (!this.canCreateDocument) return;

    this.mensaje = '';
    this.error = '';

    if (!this.tituloDocumento.trim()) {
      this.error = 'El título del documento es obligatorio.';
      return;
    }

    if (this.categoriaDocumentoId === null) {
      this.error = 'Selecciona una categoría.';
      return;
    }

    if (!this.archivoSeleccionado) {
      this.error = 'Selecciona un archivo para subir.';
      return;
    }

    this.guardando = true;

    this.documentoService.createDocumento(
      this.tituloDocumento.trim(),
      this.categoriaDocumentoId,
      this.archivoSeleccionado,
      this.descripcionDocumento.trim()
    ).subscribe({
      next: () => {
        this.mensaje =
          'Documento cargado como borrador. Puedes publicarlo desde el listado.';

        this.tituloDocumento = '';
        this.descripcionDocumento = '';
        this.archivoSeleccionado = null;

        this.cargarDocumentos();
        this.guardando = false;
      },
      error: err => {
        this.error = err.error?.message
          || 'No se pudo subir el documento.';
        this.guardando = false;
      }
    });
  }

  cambiarEstadoDocumento(
    documento: CicDocumento,
    estado: 'BORRADOR' | 'PUBLICADO' | 'ARCHIVADO'
  ): void {
    if (!this.canEditDocument) return;

    this.mensaje = '';
    this.error = '';

    this.documentoService
      .cambiarEstado(documento.id, estado)
      .subscribe({
        next: () => {
          this.mensaje = 'Estado del documento actualizado.';
          this.cargarDocumentos();
        },
        error: err => {
          this.error = err.error?.message
            || 'No se pudo cambiar el estado del documento.';
        }
      });
  }

  cargarInducciones(): void {
    this.induccionService.getAdmin().subscribe({
      next: items => this.inducciones = items,
      error: err => this.error = err.error?.message || 'No se pudieron cargar las inducciones.'
    });
  }

  seleccionarArchivoInduccion(event: Event): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0] ?? null;
    const permitidos = ['video/mp4', 'video/webm', 'video/ogg'];
    if (archivo && !permitidos.includes(archivo.type)) {
      this.error = 'Formato no permitido. Selecciona MP4, WEBM u OGG.';
      input.value = '';
      this.induccionArchivo = null;
      return;
    }
    if (archivo && archivo.size > 500 * 1024 * 1024) {
      this.error = 'El video no debe superar los 500 MB.';
      input.value = '';
      this.induccionArchivo = null;
      return;
    }
    this.induccionArchivo = archivo;
    this.error = '';
  }

  guardarInduccion(): void {
    if (this.induccionEditandoId === null ? !this.canCreateInductions : !this.canEditInductions) return;
    if (!this.induccionTitulo.trim()) { this.error = 'El título es obligatorio.'; return; }
    if (this.induccionEditandoId === null && !this.induccionArchivo) { this.error = 'Selecciona un video.'; return; }
    this.guardando = true; this.error = ''; this.mensaje = '';
    const request = this.induccionEditandoId === null
      ? this.induccionService.crear(this.induccionTitulo.trim(), this.induccionDescripcion.trim(), this.induccionArchivo!)
      : this.induccionService.actualizar(this.induccionEditandoId, this.induccionTitulo.trim(), this.induccionDescripcion.trim());
    request.subscribe({
      next: () => { this.mensaje = this.induccionEditandoId === null ? 'Inducción cargada como borrador.' : 'Inducción actualizada.'; this.limpiarFormularioInduccion(); this.cargarInducciones(); this.guardando = false; },
      error: err => { this.error = err.error?.message || 'No se pudo guardar la inducción.'; this.guardando = false; }
    });
  }

  editarInduccion(item: CicInduccion): void {
    if (!this.canEditInductions) return;
    this.induccionEditandoId = item.id; this.induccionTitulo = item.titulo; this.induccionDescripcion = item.descripcion ?? ''; this.induccionArchivo = null;
    this.mensaje = ''; this.error = '';
  }

  limpiarFormularioInduccion(): void { this.induccionEditandoId = null; this.induccionTitulo = ''; this.induccionDescripcion = ''; this.induccionArchivo = null; }

  cambiarEstadoInduccion(item: CicInduccion, estado: CicInduccionEstado): void {
    if (!this.canEditInductions) return;
    this.induccionService.cambiarEstado(item.id, estado).subscribe({
      next: () => { this.mensaje = 'Estado de la inducción actualizado.'; this.cargarInducciones(); },
      error: err => this.error = err.error?.message || 'No se pudo cambiar el estado de la inducción.'
    });
  }

  verReporteInduccion(item: CicInduccion): void {
    if (!this.canEditInductions) return;
    this.reporteInduccionId = item.id; this.reporteInduccion = [];
    this.induccionService.getReporte(item.id).subscribe({
      next: rows => this.reporteInduccion = rows,
      error: err => this.error = err.error?.message || 'No se pudo cargar el reporte.'
    });
  }

  volverAlCic(): void {
    this.router.navigate(['/cic']);
  }
}
