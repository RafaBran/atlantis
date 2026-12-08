// Contratos da revisão espaçada. Espelham RevisaoRespostas do backend.
export type DificuldadeRevisao = 'FACIL' | 'MEDIO' | 'DIFICIL';

export interface ItemRevisao {
  vinculoId: number;
  preparacaoId: number;
  cargo: string;
  nome: string;
  caminho: string;
  proximaRevisao: string;
  atrasada: boolean;
}

export interface ResultadoRevisao {
  vinculoId: number;
  proximaRevisao: string;
}
