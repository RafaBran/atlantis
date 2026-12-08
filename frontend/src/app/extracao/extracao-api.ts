import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { ExtracaoDetalhe, ExtracaoResumo, OcorrenciasPreparacao } from './modelos';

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

  ocorrenciasDaPreparacao(preparacaoId: number): Observable<OcorrenciasPreparacao> {
    return this.http.get<OcorrenciasPreparacao>(`/api/preparacoes/${preparacaoId}/ocorrencias`);
  }

  buscar(extracaoId: number): Observable<ExtracaoDetalhe> {
    return this.http.get<ExtracaoDetalhe>(`/api/extracoes/${extracaoId}`);
  }

  renomear(extracaoId: number, itemId: number, nome: string): Observable<ExtracaoDetalhe> {
    return this.http.patch<ExtracaoDetalhe>(`/api/extracoes/${extracaoId}/itens/${itemId}`, { nome });
  }

  /** Cria subtópicos a partir de um tópico, depois dos que ele já tem. */
  criarSubtopicos(extracaoId: number, itemId: number, nomes: string[]): Observable<ExtracaoDetalhe> {
    return this.http.post<ExtracaoDetalhe>(`/api/extracoes/${extracaoId}/itens/${itemId}/subtopicos`, { nomes });
  }

  /** Mescla o item com o irmão anterior do mesmo nível. */
  mesclarComAnterior(extracaoId: number, itemId: number): Observable<ExtracaoDetalhe> {
    return this.http.post<ExtracaoDetalhe>(`/api/extracoes/${extracaoId}/itens/${itemId}/mesclar-anterior`, {});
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

  /** Cargos já identificados para o edital, sem chamar a IA. */
  cargosSalvos(editalId: number): Observable<string[]> {
    return this.http.get<string[]>(`/api/editais/${editalId}/cargos`);
  }

  /** Usa os cargos salvos; com novamente=true, relê o edital com a IA e atualiza a lista. */
  identificarCargos(editalId: number, novamente: boolean): Observable<string[]> {
    return this.http.post<string[]>(`/api/editais/${editalId}/cargos/identificar?novamente=${novamente}`, null);
  }
}
