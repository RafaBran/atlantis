import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { AcaoDecisao, ComparacaoPreparacao } from './modelos';

@Injectable({ providedIn: 'root' })
export class ComparacaoApi {
  private readonly http = inject(HttpClient);

  listar(preparacaoId: number): Observable<ComparacaoPreparacao> {
    return this.http.get<ComparacaoPreparacao>(`/api/preparacoes/${preparacaoId}/comparacao`);
  }

  decidir(
    preparacaoId: number,
    ocorrenciaId: number,
    acao: AcaoDecisao,
    itemCatalogoId: number | null,
  ): Observable<ComparacaoPreparacao> {
    return this.http.post<ComparacaoPreparacao>(
      `/api/preparacoes/${preparacaoId}/comparacao/${ocorrenciaId}/decisao`,
      { acao, itemCatalogoId },
    );
  }
}
