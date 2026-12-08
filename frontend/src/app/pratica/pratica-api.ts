import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { AlternativaResposta, PraticaItem, ResultadoTentativa, TipoQuestao } from './modelos';

/** Chamadas HTTP da prática de estudo (flashcards e questões). */
@Injectable({ providedIn: 'root' })
export class PraticaApi {
  private readonly http = inject(HttpClient);

  private base(vinculoId: number): string {
    return `/api/vinculos/${vinculoId}/pratica`;
  }

  detalhe(vinculoId: number): Observable<PraticaItem> {
    return this.http.get<PraticaItem>(this.base(vinculoId));
  }

  criarFlashcard(vinculoId: number, frente: string, verso: string): Observable<PraticaItem> {
    return this.http.post<PraticaItem>(`${this.base(vinculoId)}/flashcards`, { frente, verso });
  }

  gerarFlashcards(vinculoId: number): Observable<PraticaItem> {
    return this.http.post<PraticaItem>(`${this.base(vinculoId)}/flashcards/gerar`, null);
  }

  decidirFlashcard(vinculoId: number, id: number, aceitar: boolean): Observable<PraticaItem> {
    return this.http.post<PraticaItem>(`${this.base(vinculoId)}/flashcards/${id}/decisao`, { aceitar });
  }

  criarQuestao(
    vinculoId: number,
    enunciado: string,
    tipo: TipoQuestao,
    alternativas: AlternativaResposta[],
  ): Observable<PraticaItem> {
    return this.http.post<PraticaItem>(`${this.base(vinculoId)}/questoes`, { enunciado, tipo, alternativas });
  }

  gerarQuestoes(vinculoId: number): Observable<PraticaItem> {
    return this.http.post<PraticaItem>(`${this.base(vinculoId)}/questoes/gerar`, null);
  }

  decidirQuestao(vinculoId: number, id: number, aceitar: boolean): Observable<PraticaItem> {
    return this.http.post<PraticaItem>(`${this.base(vinculoId)}/questoes/${id}/decisao`, { aceitar });
  }

  responder(vinculoId: number, questaoId: number, letra: string): Observable<ResultadoTentativa> {
    return this.http.post<ResultadoTentativa>(`${this.base(vinculoId)}/questoes/${questaoId}/tentativas`, { letra });
  }
}
