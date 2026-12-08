import { Component, computed, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { NgTemplateOutlet } from '@angular/common';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { ExtracaoApi } from './extracao-api';
import { ExtracaoDetalhe, NoItem } from './modelos';

/**
 * Sugere a divisão de um texto em itens: uma frase por item, separadas por quebra de linha, ponto final
 * ou ponto e vírgula, sem remover marcadores de lista. Não separa números como 9.985.
 */
export function dividirEmItens(texto: string): string[] {
  return texto
    .split(/\n+/)
    // Não separa logo depois de um número de lista ("1. Ecologia"), para não deixar "1." sozinho.
    .flatMap((linha) => linha.split(/(?<=[.;])(?<!(?:^|\s)\d+\.)\s+/))
    .map((trecho) => trecho.replace(/^\s*(?:[•\-–]|\d+[.)]|[a-zA-Z][.)])\s+/, '').trim())
    .filter((trecho) => trecho.length > 0);
}

/**
 * Revisão de uma extração feita pela IA. Enquanto for proposta, o responsável pode renomear
 * e remover itens. Só a aprovação torna a estrutura de referência; nada vai ao catálogo sozinho.
 */
@Component({
  selector: 'app-extracao-revisao',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    NgTemplateOutlet,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './extracao-revisao.html',
  styleUrl: './extracao-revisao.scss',
})
export class ExtracaoRevisao {
  private readonly rota = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(ExtracaoApi);

  readonly extracaoId = Number(this.rota.snapshot.paramMap.get('id'));

  readonly extracao = signal<ExtracaoDetalhe | null>(null);
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);
  readonly ocupado = signal(false);
  readonly editandoId = signal<number | null>(null);

  readonly rascunho = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.maxLength(200)],
  });

  readonly dividindoId = signal<number | null>(null);
  /** Um subtópico por linha. Começa com a sugestão tirada do texto original, editável antes de criar. */
  readonly textoDivisao = new FormControl('', { nonNullable: true });

  readonly proposta = computed(() => this.extracao()?.status === 'PROPOSTA');

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.buscar(this.extracaoId).subscribe({
      next: (e) => {
        this.extracao.set(e);
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar a extração.'));
        this.carregando.set(false);
      },
    });
  }

  iniciarEdicao(item: NoItem): void {
    this.editandoId.set(item.id);
    this.rascunho.setValue(item.nome);
  }

  cancelarEdicao(): void {
    this.editandoId.set(null);
  }

  salvarEdicao(item: NoItem): void {
    if (this.rascunho.invalid) {
      this.rascunho.markAsTouched();
      return;
    }
    this.executar(
      this.api.renomear(this.extracaoId, item.id, this.rascunho.value.trim()),
      'Item atualizado.',
      () => this.editandoId.set(null),
    );
  }

  remover(item: NoItem): void {
    this.executar(this.api.removerItem(this.extracaoId, item.id), "Item removido.");
  }

  iniciarDivisao(item: NoItem): void {
    this.dividindoId.set(item.id);
    this.textoDivisao.setValue(dividirEmItens(item.textoOriginal ?? item.nome).join('\n'));
  }

  cancelarDivisao(): void {
    this.dividindoId.set(null);
  }

  salvarDivisao(item: NoItem): void {
    const nomes = this.textoDivisao.value.split('\n').map((l) => l.trim()).filter((l) => l.length > 0);
    if (nomes.length === 0) {
      this.erro.set('Informe ao menos um subtópico.');
      return;
    }
    this.executar(
      this.api.criarSubtopicos(this.extracaoId, item.id, nomes),
      'Subtópicos criados.',
      () => this.dividindoId.set(null),
    );
  }

  mesclarComAnterior(item: NoItem): void {
    this.executar(this.api.mesclarComAnterior(this.extracaoId, item.id), 'Item mesclado com o anterior.');
  }

  aprovar(): void {
    this.executar(
      this.api.aprovar(this.extracaoId),
      'Estrutura aprovada. Ela passa a ser a referência desta preparação.',
    );
  }

  descartar(): void {
    this.executar(this.api.descartar(this.extracaoId), 'Extração descartada.');
  }

  voltar(): void {
    this.router.navigate(['/']);
  }

  private executar(
    operacao: Observable<unknown>,
    sucesso: string,
    aoConcluir: () => void = () => undefined,

  ): void {
    this.ocupado.set(true);
    this.erro.set(null);
    this.mensagem.set(null);
    operacao.subscribe({
      next: () => {
        aoConcluir();
        this.ocupado.set(false);
        this.mensagem.set(sucesso);
        // A árvore é recarregada inteira, para refletir remoções em cascata.
        this.carregar();
      },
      error: (e: unknown) => {
        this.ocupado.set(false);
        this.erro.set(mensagemDeErro(e, 'Não foi possível concluir a ação.'));
      },
    });
  }
}
