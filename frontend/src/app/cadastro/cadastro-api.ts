import type { CorPreparacao } from './cores';

export interface AtualizacaoPreparacao {
  modalidade?: Modalidade;
  cor?: CorPreparacao;
  cargo?: string;
}
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CargoResposta,
  ConcursoResposta,
  Modalidade,
  NomeResposta,
  PreparacaoResposta,
} from './modelos';

/** Chamadas HTTP do cadastro. Não contém regras de negócio: essas ficam no backend. */
@Injectable({ providedIn: 'root' })
export class CadastroApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api';

  listarPreparacoes(): Observable<PreparacaoResposta[]> {
    return this.http.get<PreparacaoResposta[]>(`${this.base}/preparacoes`);
  }

  listarOrgaos(): Observable<NomeResposta[]> {
    return this.http.get<NomeResposta[]>(`${this.base}/orgaos`);
  }

  criarOrgao(nome: string): Observable<NomeResposta> {
    return this.http.post<NomeResposta>(`${this.base}/orgaos`, { nome });
  }

  criarConcurso(nome: string, orgaoId: number): Observable<ConcursoResposta> {
    return this.http.post<ConcursoResposta>(`${this.base}/concursos`, { nome, orgaoId });
  }

  criarCargo(concursoId: number, nome: string): Observable<CargoResposta> {
    return this.http.post<CargoResposta>(`${this.base}/concursos/${concursoId}/cargos`, { nome });
  }

  /** Renomeia o órgão. Vale para todos os concursos e preparações dele. */
  atualizarOrgao(id: number, nome: string): Observable<NomeResposta> {
    return this.http.patch<NomeResposta>(`${this.base}/orgaos/${id}`, { nome });
  }

  /** Renomeia o concurso. Vale para todos os cargos dele. */
  atualizarConcurso(id: number, nome: string): Observable<ConcursoResposta> {
    return this.http.patch<ConcursoResposta>(`${this.base}/concursos/${id}`, { nome });
  }

  /** Edita a preparação. Só os campos enviados são alterados. */
  atualizarPreparacao(id: number, dados: AtualizacaoPreparacao): Observable<PreparacaoResposta> {
    return this.http.patch<PreparacaoResposta>(`${this.base}/preparacoes/${id}`, dados);
  }

  criarPreparacao(cargoId: number, modalidade: Modalidade, cor: CorPreparacao | null = null): Observable<PreparacaoResposta> {
    return this.http.post<PreparacaoResposta>(`${this.base}/preparacoes`, { cargoId, modalidade, cor });
  }

  buscarPreparacao(id: number): Observable<PreparacaoResposta> {
    return this.http.get<PreparacaoResposta>(`${this.base}/preparacoes/${id}`);
  }
}
