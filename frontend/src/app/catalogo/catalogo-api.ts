import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { DisciplinaArvore, ItemCatalogo, NivelConteudo, OrigemItem, TopicoArvore, VinculoConteudo } from './modelos';

/** Chamadas HTTP do catálogo e dos vínculos com a preparação. */
@Injectable({ providedIn: 'root' })
export class CatalogoApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api';

  listarArvore(): Observable<DisciplinaArvore[]> {
    return this.http.get<DisciplinaArvore[]>(`${this.base}/catalogo`);
  }

  listarOrigens(): Observable<OrigemItem[]> {
    return this.http.get<OrigemItem[]>(`${this.base}/catalogo/origens`);
  }

  criarDisciplina(nome: string): Observable<DisciplinaArvore> {
    return this.http.post<DisciplinaArvore>(`${this.base}/catalogo/disciplinas`, { nome });
  }

  criarTopico(disciplinaId: number, nome: string, descricao: string): Observable<TopicoArvore> {
    return this.http.post<TopicoArvore>(
      `${this.base}/catalogo/disciplinas/${disciplinaId}/topicos`,
      { nome, descricao },
    );
  }

  criarSubtopico(topicoId: number, nome: string): Observable<ItemCatalogo> {
    return this.http.post<ItemCatalogo>(`${this.base}/catalogo/topicos/${topicoId}/subtopicos`, { nome });
  }

  listarVinculos(preparacaoId: number): Observable<VinculoConteudo[]> {
    return this.http.get<VinculoConteudo[]>(`${this.base}/preparacoes/${preparacaoId}/conteudos`);
  }

  vincular(preparacaoId: number, nivel: NivelConteudo, itemId: number): Observable<VinculoConteudo> {
    return this.http.post<VinculoConteudo>(
      `${this.base}/preparacoes/${preparacaoId}/conteudos`,
      { nivel, itemId },
    );
  }

  desvincular(preparacaoId: number, vinculoId: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/preparacoes/${preparacaoId}/conteudos/${vinculoId}`);
  }
}
