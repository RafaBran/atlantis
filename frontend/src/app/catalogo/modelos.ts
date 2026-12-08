import type { CorPreparacao } from '../cadastro/cores';
// Contratos da API do catálogo. Espelham CatalogoRespostas e CatalogoDtos do backend.

export type NivelConteudo = 'DISCIPLINA' | 'TOPICO' | 'SUBTOPICO';

export interface ItemCatalogo {
  id: number;
  nome: string;
}

export interface TopicoArvore {
  id: number;
  nome: string;
  descricao: string | null;
  subtopicos: ItemCatalogo[];
}

export interface DisciplinaArvore {
  id: number;
  nome: string;
  topicos: TopicoArvore[];
}

export interface VinculoConteudo {
  id: number;
  nivel: NivelConteudo;
  itemId: number;
  nome: string;
  caminho: string;
  criadoEm: string;
}

/** Uma preparação de onde o item veio. */
export interface PreparacaoOrigem {
  preparacaoId: number;
  rotulo: string;
  cor: CorPreparacao;
}

/** Origem de um item do catálogo: as preparações (cargo e concurso) que o trouxeram do edital. */
export interface OrigemItem {
  nivel: NivelConteudo;
  itemId: number;
  preparacoes: PreparacaoOrigem[];
}
