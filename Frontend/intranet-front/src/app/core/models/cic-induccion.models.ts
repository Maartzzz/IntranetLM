export type CicInduccionEstado = 'BORRADOR' | 'PUBLICADO' | 'ARCHIVADO';

export interface CicInduccion {
  id: number;
  titulo: string;
  descripcion: string | null;
  videoUrl: string;
  tipoMime: string;
  tamanoBytes: number;
  duracionSegundos: number | null;
  estado: CicInduccionEstado;
  creadoPor: string;
  creadoEn: string;
  publicadoEn: string | null;
}

export interface CicInduccionMiRegistro {
  induccionId: number;
  revisadaEn: string | null;
  vistaEn: string | null;
  segundosVisualizados: number;
  duracionSegundos: number | null;
  revisada: boolean;
  vista: boolean;
}

export interface CicInduccionReporte {
  induccionId: number;
  username: string;
  nombreCompleto: string;
  revisadaEn: string | null;
  vistaEn: string | null;
  segundosVisualizados: number;
  duracionSegundos: number | null;
  revisada: boolean;
  vista: boolean;
}
