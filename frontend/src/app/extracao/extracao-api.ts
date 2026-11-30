import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { ExtracaoDetalhe, ExtracaoResumo } from './modelos';

/** Chamadas HTTP da extração por IA e da revisão. */
@Injectable({ providedIn: 'root' })
export class ExtracaoApi {
  private readonly http = inject(HttpClient);

  extrair(editalId: number, cargo: string | null): Observable<ExtracaoDetalhe> {
    return this.http.post<ExtracaoDetalhe>(`/api/editais/${editalId}/extracoes`, { cargo });
  }

  listarDaPreparacao(preparacaoId: number): Observable<ExtracaoResumo[]> {
    return this.http.get<ExtracaoResumo[]>(`/api/preparacoes/${preparacaoId}/extracoes`);
  }

  buscar(extracaoId: number): Observable<ExtracaoDetalhe> {
    return this.http.get<ExtracaoDetalhe>(`/api/extracoes/${extracaoId}`);
  }

  renomear(extracaoId: number, itemId: number, nome: string): Observable<ExtracaoDetalhe> {
    return this.http.patch<ExtracaoDetalhe>(`/api/extracoes/${extracaoId}/itens/${itemId}`, { nome });
  }

  removerItem(extracaoId: number, itemId: number): Observable<void> {
    return this.http.delete<void>(`/api/extracoes/${extracaoId}/itens/${itemId}`);
  }

  aprovar(extracaoId: number): Observable<ExtracaoDetalhe> {
    return this.http.post<ExtracaoDetalhe>(`/api/extracoes/${extracaoId}/aprovar`, null);
  }

  descartar(extracaoId: number): Observable<ExtracaoDetalhe> {
    return this.http.post<ExtracaoDetalhe>(`/api/extracoes/${extracaoId}/descartar`, null);
  }
}
