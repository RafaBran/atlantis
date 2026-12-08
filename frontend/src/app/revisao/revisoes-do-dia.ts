import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';

import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { DificuldadeRevisao, ItemRevisao } from './modelos';
import { RevisaoApi } from './revisao-api';

/** Revisões devidas hoje (e as atrasadas), mostradas na tela inicial. */
@Component({
  selector: 'app-revisoes-do-dia',
  imports: [RouterLink, MatButtonModule, MatCardModule],
  templateUrl: './revisoes-do-dia.html',
  styleUrl: './revisoes-do-dia.scss',
})
export class RevisoesDoDia {
  private readonly api = inject(RevisaoApi);

  readonly itens = signal<ItemRevisao[]>([]);
  readonly ocupado = signal(false);
  readonly erro = signal<string | null>(null);

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.api.devidas().subscribe({
      next: (lista) => this.itens.set(lista),
      error: (e: unknown) => this.erro.set(mensagemDeErro(e, 'Não foi possível carregar as revisões.')),
    });
  }

  registrar(item: ItemRevisao, dificuldade: DificuldadeRevisao): void {
    this.ocupado.set(true);
    this.erro.set(null);
    this.api.registrar(item.vinculoId, dificuldade).subscribe({
      next: () => {
        this.ocupado.set(false);
        this.itens.update((lista) => lista.filter((i) => i.vinculoId !== item.vinculoId));
      },
      error: (e: unknown) => {
        this.ocupado.set(false);
        this.erro.set(mensagemDeErro(e, 'Não foi possível registrar a revisão.'));
      },
    });
  }
}
