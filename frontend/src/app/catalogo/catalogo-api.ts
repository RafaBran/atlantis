import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { DisciplinaArvore, ItemCatalogo, NivelConteudo, OrigemItem, TopicoArvore, VinculoConteudo } from './modelos';

/** Caminho da API para cada nível do catálogo. */
export type NivelCatalogo = 'disciplinas' | 'topicos' | 'subtopicos';

/** O que a exclusão afeta: preparações que perdem o conteúdo, vínculos e itens removidos. */
export interface ImpactoExclusao {
  preparacoes: string[];
  vinculos: number;
  itens: number;
}

/** Chamadas HTTP do catálogo e dos vínculos com a preparação. */
@Injectable({ providedIn: 'root' })
export class CatalogoApi {
  private readonly http = inject(HttpClient);
  private readonly base = '/api';

  listarArvore(): Observable<DisciplinaArvore[]> {
    return this.http.get<DisciplinaArvore[]>(`${this.base}/catalogo`);
  }

  /** Renomeia disciplina, tópico (com descrição) ou subtópico. */
  renomearItem(nivel: NivelCatalogo, id: number, corpo: { nome: string; descricao?: string }): Observable<unknown> {
    return this.http.patch(`${this.base}/catalogo/${nivel}/${id}`, corpo);
  }

  /** O que será afetado ao excluir o item e tudo que está abaixo dele. */
  impactoExclusao(nivel: NivelCatalogo, id: number): Observable<ImpactoExclusao> {
    return this.http.get<ImpactoExclusao>(`${this.base}/catalogo/${nivel}/${id}/impacto`);
  }

  /** Exclui o item e os que estão abaixo dele; desfaz vínculos e ocorrências ligadas a eles. */
  excluirItem(nivel: NivelCatalogo, id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/catalogo/${nivel}/${id}`);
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
