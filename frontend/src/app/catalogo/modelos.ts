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
