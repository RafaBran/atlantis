import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { EditalResumo, PainelResposta } from './modelos';

@Injectable({ providedIn: 'root' })
export class PainelApi {
  private readonly http = inject(HttpClient);

  buscar(preparacaoId: number): Observable<PainelResposta> {
    return this.http.get<PainelResposta>(`/api/preparacoes/${preparacaoId}/painel`);
  }

  listarEditais(preparacaoId: number): Observable<EditalResumo[]> {
    return this.http.get<EditalResumo[]>(`/api/preparacoes/${preparacaoId}/editais`);
  }

  enviarEdital(preparacaoId: number, arquivo: File): Observable<EditalResumo> {
    const corpo = new FormData();
    corpo.append('arquivo', arquivo, arquivo.name);
    return this.http.post<EditalResumo>(`/api/preparacoes/${preparacaoId}/editais`, corpo);
  }

  apagarEdital(preparacaoId: number, numero: number): Observable<void> {
    return this.http.delete<void>(`/api/preparacoes/${preparacaoId}/editais/${numero}`);
  }

  urlArquivo(preparacaoId: number, numero: number): string {
    return `/api/preparacoes/${preparacaoId}/editais/${numero}/arquivo`;
  }
}
