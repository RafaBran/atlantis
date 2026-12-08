import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { RevisoesDoDia } from '../revisao/revisoes-do-dia';
import { CadastroApi } from './cadastro-api';
import { hexDaCor, nomeDaCor } from './cores';
import { Modalidade, PreparacaoResposta } from './modelos';

const ROTULOS_MODALIDADE: Record<Modalidade, string> = {
  PRE_EDITAL: 'Pré-edital',
  POS_EDITAL: 'Pós-edital',
};

@Component({
  selector: 'app-preparacoes-lista',
  imports: [RouterLink, DatePipe, MatButtonModule, MatCardModule, MatProgressSpinnerModule, RevisoesDoDia],
  templateUrl: './preparacoes-lista.html',
  styleUrl: './preparacoes-lista.scss',
})
export class PreparacoesLista {
  private readonly api = inject(CadastroApi);
  private readonly router = inject(Router);
  readonly hexDaCor = hexDaCor;
  readonly nomeDaCor = nomeDaCor;

  readonly preparacoes = signal<PreparacaoResposta[]>([]);
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.listarPreparacoes().subscribe({
      next: (lista) => {
        this.preparacoes.set(lista);
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar as preparações.'));
        this.carregando.set(false);
      },
    });
  }

  /** O cartão inteiro abre a preparação. */
  abrir(id: number): void {
    this.router.navigate(['/preparacoes', id]);
  }

  rotuloModalidade(modalidade: Modalidade): string {
    return ROTULOS_MODALIDADE[modalidade];
  }
}

/** Extrai a mensagem da regra do problem+json do backend, quando existir. */
export function mensagemDeErro(erro: unknown, padrao: string): string {
  if (erro instanceof HttpErrorResponse) {
    if (erro.status === 0) {
      return 'Não foi possível conectar ao servidor. Verifique se o backend está rodando.';
    }
    const detalhe = erro.error?.detail;
    if (typeof detalhe === 'string' && detalhe.length > 0) {
      return detalhe;
    }
  }
  return padrao;
}
