export type CicAvisoPrioridad = 'NORMAL' | 'IMPORTANTE' | 'URGENTE';
export type CicAvisoEstado = 'BORRADOR' | 'PUBLICADO' | 'ARCHIVADO';

export interface CicAviso {
  id: number;
  titulo: string;
  resumen: string | null;
  contenido: string;
  prioridad: CicAvisoPrioridad;
  estado: CicAvisoEstado;
  vigenteDesde: string | null;
  vigenteHasta: string | null;
  creadoPor: string;
  creadoEn: string;
  actualizadoEn: string;
  publicadoEn: string | null;
  imagenUrl?: string | null;
}
