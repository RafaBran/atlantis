// Contratos do estudo de um item vinculado. Espelham EstudoRespostas do backend.
import { NivelItem } from '../extracao/modelos';

export type SituacaoRascunho = 'GERADO' | 'ACEITO' | 'DESCARTADO';

export interface MaterialResposta {
  id: number;
  titulo: string;
  url: string;
  observacao: string | null;
}

export interface RascunhoResposta {
  id: number;
  texto: string;
  modelo: string;
  situacao: SituacaoRascunho;
  geradoEm: string;
  decididoEm: string | null;
}

export interface EstudoItem {
  vinculoId: number;
  nivel: NivelItem;
  nome: string;
  caminho: string;
  textoOriginal: string | null;
  paginaOriginal: number | null;
  estudadoEm: string | null;
  nota: string | null;
  materiais: MaterialResposta[];
  rascunhos: RascunhoResposta[];
}
