// Contratos da tela operacional da preparação. Espelham PainelRespostas do backend.
import type { CorPreparacao } from '../cadastro/cores';
import { Modalidade } from '../cadastro/modelos';

export interface PreparacaoResumo {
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

export interface ContagemConteudos {
  disciplinas: number;
  topicos: number;
  subtopicos: number;
  total: number;
}

export interface CargoPainel {
  cargoId: number;
  nome: string;
  preparacaoId: number | null;
  atual: boolean;
}

export interface PainelResposta {
  preparacao: PreparacaoResumo;
  situacao: string;
  conteudos: ContagemConteudos;
  cargos: CargoPainel[];
  proximasAcoes: string[];
}

export interface EditalResumo {
  id: number;
  numero: number;
  nomeArquivo: string;
  tamanhoBytes: number;
  sha256: string;
  enviadoEm: string;
}
