import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { DificuldadeRevisao, ItemRevisao, ResultadoRevisao } from './modelos';

/** Chamadas HTTP das revisões espaçadas. */
@Injectable({ providedIn: 'root' })
export class RevisaoApi {
  private readonly http = inject(HttpClient);

  devidas(): Observable<ItemRevisao[]> {
    return this.http.get<ItemRevisao[]>('/api/revisoes');
  }

  registrar(vinculoId: number, dificuldade: DificuldadeRevisao): Observable<ResultadoRevisao> {
    return this.http.post<ResultadoRevisao>(`/api/vinculos/${vinculoId}/revisoes`, { dificuldade });
  }
}
