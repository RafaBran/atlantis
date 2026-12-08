import type { CorPreparacao } from './cores';
// Contratos da API do cadastro. Espelham os DTOs do backend
// (cadastro/aplicacao/CadastroRespostas e cadastro/api/CadastroDtos).

export type Modalidade = 'PRE_EDITAL' | 'POS_EDITAL';

export interface NomeResposta {
  id: number;
  nome: string;
}

export interface ConcursoResposta {
  id: number;
  nome: string;
  orgaoId: number;
  orgao: string;
  bancaId: number | null;
  banca: string | null;
}

export interface CargoResposta {
  id: number;
  nome: string;
  concursoId: number;
  concurso: string;
}

export interface PreparacaoResposta {
  id: number;
  cargoId: number;
  cargo: string;
  concursoId: number;
  concurso: string;
  orgaoId: number;
  orgao: string;
  modalidade: Modalidade;
  cor: CorPreparacao;
  criadaEm: string;
}
