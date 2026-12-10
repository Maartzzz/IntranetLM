export type CicEventoEstado = 'BORRADOR' | 'PUBLICADO' | 'ARCHIVADO';

export interface CicEvento {
  id: number;
  titulo: string;
  descripcion: string | null;
  fechaInicio: string;
  fechaFin: string;
  ubicacion: string | null;
  url: string | null;
  estado: CicEventoEstado;
  creadoPor: string;
  creadoEn: string;
  publicadoEn: string | null;
}

export interface CicEventoRequest {
  titulo: string;
  descripcion: string;
  fechaInicio: string;
  fechaFin: string;
  ubicacion: string;
  url: string;
}
