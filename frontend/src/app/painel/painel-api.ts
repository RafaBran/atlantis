import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { PainelResposta } from './modelos';

@Injectable({ providedIn: 'root' })
export class PainelApi {
  private readonly http = inject(HttpClient);

  buscar(preparacaoId: number): Observable<PainelResposta> {
    return this.http.get<PainelResposta>(`/api/preparacoes/${preparacaoId}/painel`);
  }
}
