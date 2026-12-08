import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { ComparacaoApi } from './comparacao-api';
import { AcaoDecisao, ComparacaoPreparacao, ItemComparacao } from './modelos';

/**
 * Comparação do edital aprovado com o catálogo. O sistema sugere itens com o mesmo nome;
 * cada vínculo só é criado quando você decide (usar existente, criar novo ou ignorar).
 */
@Component({
  selector: 'app-comparacao-revisao',
  imports: [RouterLink, MatButtonModule, MatCardModule, MatProgressSpinnerModule],
  templateUrl: './comparacao-revisao.html',
  styleUrl: './comparacao-revisao.scss',
})
export class ComparacaoRevisao {
  private readonly rota = inject(ActivatedRoute);
  private readonly api = inject(ComparacaoApi);

  readonly preparacaoId = Number(this.rota.snapshot.paramMap.get('id'));

  readonly dados = signal<ComparacaoPreparacao | null>(null);
  readonly carregando = signal(false);
  readonly ocupado = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);

  readonly pendentes = computed(() => this.dados()?.itens.filter((i) => i.situacao === 'PENDENTE').length ?? 0);
  readonly resolvidos = computed(() => this.dados()?.itens.filter((i) => i.situacao === 'RESOLVIDA').length ?? 0);
  readonly ignorados = computed(() => this.dados()?.itens.filter((i) => i.situacao === 'IGNORADA').length ?? 0);

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.listar(this.preparacaoId).subscribe({
      next: (d) => {
        this.dados.set(d);
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar a comparação.'));
        this.carregando.set(false);
      },
    });
  }

  decidir(item: ItemComparacao, acao: AcaoDecisao, itemCatalogoId: number | null = null): void {
    this.ocupado.set(true);
    this.erro.set(null);
    this.mensagem.set(null);
    this.api.decidir(this.preparacaoId, item.id, acao, itemCatalogoId).subscribe({
      next: (d) => {
        this.dados.set(d);
        this.ocupado.set(false);
        this.mensagem.set(this.textoDaDecisao(acao));
      },
      error: (e: unknown) => {
        this.ocupado.set(false);
        this.erro.set(mensagemDeErro(e, 'Não foi possível registrar a decisão.'));
      },
    });
  }

  rotuloNivel(nivel: string): string {
    return nivel === 'DISCIPLINA' ? 'Disciplina' : nivel === 'TOPICO' ? 'Tópico' : 'Subtópico';
  }

  private textoDaDecisao(acao: AcaoDecisao): string {
    switch (acao) {
      case 'USAR_EXISTENTE': return 'Item do catálogo vinculado à preparação.';
      case 'CRIAR_NOVO': return 'Item criado no catálogo e vinculado à preparação.';
      case 'IGNORAR': return 'Item ignorado nesta preparação.';
    }
  }
}
