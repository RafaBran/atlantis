import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { EstudoItem } from './modelos';

/** Chamadas HTTP do estudo de um item vinculado. */
@Injectable({ providedIn: 'root' })
export class EstudoApi {
  private readonly http = inject(HttpClient);

  private base(vinculoId: number): string {
    return `/api/vinculos/${vinculoId}/estudo`;
  }

  detalhe(vinculoId: number): Observable<EstudoItem> {
    return this.http.get<EstudoItem>(this.base(vinculoId));
  }

  salvarNota(vinculoId: number, texto: string): Observable<EstudoItem> {
    return this.http.put<EstudoItem>(`${this.base(vinculoId)}/nota`, { texto });
  }

  marcarEstudado(vinculoId: number, estudado: boolean): Observable<EstudoItem> {
    return this.http.put<EstudoItem>(`${this.base(vinculoId)}/estudado`, { estudado });
  }

  adicionarMaterial(
    vinculoId: number,
    titulo: string,
    url: string,
    observacao: string | null,
  ): Observable<EstudoItem> {
    return this.http.post<EstudoItem>(`${this.base(vinculoId)}/materiais`, { titulo, url, observacao });
  }

  removerMaterial(vinculoId: number, materialId: number): Observable<EstudoItem> {
    return this.http.delete<EstudoItem>(`${this.base(vinculoId)}/materiais/${materialId}`);
  }

  gerarRascunho(vinculoId: number): Observable<EstudoItem> {
    return this.http.post<EstudoItem>(`${this.base(vinculoId)}/rascunhos`, null);
  }

  decidirRascunho(vinculoId: number, rascunhoId: number, aceitar: boolean): Observable<EstudoItem> {
    return this.http.post<EstudoItem>(`${this.base(vinculoId)}/rascunhos/${rascunhoId}/decisao`, { aceitar });
  }
}
