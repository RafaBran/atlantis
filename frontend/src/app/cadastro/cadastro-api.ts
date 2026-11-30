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

  criarPreparacao(cargoId: number, modalidade: Modalidade): Observable<PreparacaoResposta> {
    return this.http.post<PreparacaoResposta>(`${this.base}/preparacoes`, { cargoId, modalidade });
  }

  buscarPreparacao(id: number): Observable<PreparacaoResposta> {
    return this.http.get<PreparacaoResposta>(`${this.base}/preparacoes/${id}`);
  }
}
