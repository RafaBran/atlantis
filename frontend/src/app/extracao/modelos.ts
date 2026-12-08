// Contratos da extração do edital por IA. Espelham ExtracaoRespostas do backend.

export type StatusExtracao = 'PROPOSTA' | 'APROVADA' | 'DESCARTADA';
export type NivelItem = 'DISCIPLINA' | 'TOPICO' | 'SUBTOPICO';
export type Escopo = 'COMUM' | 'ESPECIFICO';

export interface ExtracaoResumo {
  id: number;
  editalVersaoId: number;
  numeroVersao: number;
  status: StatusExtracao;
  modelo: string;
  criadaEm: string;
  aprovadaEm: string | null;
}

export interface NoItem {
  id: number;
  nivel: NivelItem;
  nome: string;
  textoOriginal: string | null;
  pagina: number | null;
  escopo: Escopo | null;
  cargo: string | null;
  filhos: NoItem[];
}

/** Estrutura aprovada da preparação (ocorrências do edital). extracaoId é nulo se não houver aprovação. */
export interface OcorrenciasPreparacao {
  extracaoId: number | null;
  numeroVersaoEdital: number | null;
  aprovadaEm: string | null;
  disciplinas: NoItem[];
}

export interface ExtracaoDetalhe {
  id: number;
  status: StatusExtracao;
  modelo: string;
  numeroVersaoEdital: number;
  nomeArquivo: string;
  criadaEm: string;
  aprovadaEm: string | null;
  disciplinas: NoItem[];
}
