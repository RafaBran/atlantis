// Contratos da comparação do edital com o catálogo. Espelham ComparacaoRespostas do backend.
import { NivelItem, Escopo } from '../extracao/modelos';

export type SituacaoOcorrencia = 'PENDENTE' | 'RESOLVIDA' | 'IGNORADA';
export type AcaoDecisao = 'USAR_EXISTENTE' | 'CRIAR_NOVO' | 'IGNORAR';

export interface Candidato {
  id: number;
  nivel: NivelItem;
  nome: string;
  caminho: string;
}

export interface ItemComparacao {
  id: number;
  nivel: NivelItem;
  nome: string;
  caminho: string;
  pagina: number | null;
  escopo: Escopo | null;
  cargo: string | null;
  situacao: SituacaoOcorrencia;
  podeResolver: boolean;
  itemCatalogoId: number | null;
  itemCatalogoNivel: NivelItem | null;
  candidatos: Candidato[];
}

/** Item que a preparação já tinha vinculado, confrontado com o edital aprovado. */
export interface ItemPlano {
  vinculoId: number;
  nivel: NivelItem;
  nome: string;
  caminho: string;
}

export interface ResumoPlano {
  confirmados: ItemPlano[];
  conferir: ItemPlano[];
  naoConstam: ItemPlano[];
}

export interface ComparacaoPreparacao {
  extracaoId: number | null;
  numeroVersaoEdital: number | null;
  itens: ItemComparacao[];
  resumo: ResumoPlano | null;
}
