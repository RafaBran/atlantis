// Contratos da prática de estudo. Espelham PraticaRespostas do backend.
import { NivelItem } from '../extracao/modelos';

export type Origem = 'MANUAL' | 'IA';
export type TipoQuestao = 'MULTIPLA_ESCOLHA' | 'CERTO_ERRADO';
export type SituacaoFlashcard = 'SUGERIDO' | 'ACEITO' | 'DESCARTADO';
export type SituacaoQuestao = 'SUGERIDA' | 'ACEITA' | 'DESCARTADA';

export interface FlashcardResposta {
  id: number;
  frente: string;
  verso: string;
  origem: Origem;
  situacao: SituacaoFlashcard;
}

export interface AlternativaResposta {
  letra: string;
  texto: string;
  correta: boolean;
}

export interface QuestaoResposta {
  id: number;
  enunciado: string;
  tipo: TipoQuestao;
  origem: Origem;
  situacao: SituacaoQuestao;
  alternativas: AlternativaResposta[];
  tentativas: number;
  acertos: number;
}

export interface PraticaItem {
  vinculoId: number;
  nivel: NivelItem;
  nome: string;
  caminho: string;
  flashcards: FlashcardResposta[];
  questoes: QuestaoResposta[];
}

export interface ResultadoTentativa {
  acertou: boolean;
  letraCorreta: string;
}
