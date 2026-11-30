import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { forkJoin } from 'rxjs';

import { CadastroApi } from '../cadastro/cadastro-api';
import { PreparacaoResposta } from '../cadastro/modelos';
import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { CatalogoApi } from './catalogo-api';
import { DisciplinaArvore, NivelConteudo, VinculoConteudo } from './modelos';

interface OpcaoItem {
  valor: string;
  rotulo: string;
}

/**
 * Conteúdos de uma preparação: mostra o que já está vinculado e permite vincular
 * ou desvincular itens do catálogo. Os vínculos referenciam o item; não copiam o texto.
 */
@Component({
  selector: 'app-preparacao-conteudos',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatProgressSpinnerModule,
    MatSelectModule,
  ],
  templateUrl: './preparacao-conteudos.html',
  styleUrl: './preparacao-conteudos.scss',
})
export class PreparacaoConteudos {
  private readonly rota = inject(ActivatedRoute);
  private readonly cadastro = inject(CadastroApi);
  private readonly catalogo = inject(CatalogoApi);

  readonly preparacaoId = Number(this.rota.snapshot.paramMap.get('id'));

  readonly preparacao = signal<PreparacaoResposta | null>(null);
  readonly vinculos = signal<VinculoConteudo[]>([]);
  readonly opcoes = signal<OpcaoItem[]>([]);
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);

  readonly escolha = new FormControl<string>('', {
    nonNullable: true,
    validators: [Validators.required],
  });

  /** Opções ainda não vinculadas, para não oferecer duplicatas. */
  readonly opcoesDisponiveis = computed(() => {
    const usados = new Set(this.vinculos().map((v) => `${v.nivel}:${v.itemId}`));
    return this.opcoes().filter((o) => !usados.has(o.valor));
  });

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    forkJoin({
      preparacoes: this.cadastro.listarPreparacoes(),
      arvore: this.catalogo.listarArvore(),
      vinculos: this.catalogo.listarVinculos(this.preparacaoId),
    }).subscribe({
      next: ({ preparacoes, arvore, vinculos }) => {
        this.preparacao.set(preparacoes.find((p) => p.id === this.preparacaoId) ?? null);
        this.vinculos.set(vinculos);
        this.opcoes.set(montarOpcoes(arvore));
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar a preparação.'));
        this.carregando.set(false);
      },
    });
  }

  vincular(): void {
    if (this.escolha.invalid) {
      this.escolha.markAsTouched();
      return;
    }
    const [nivel, id] = this.escolha.value.split(':');
    this.mensagem.set(null);
    this.erro.set(null);
    this.catalogo.vincular(this.preparacaoId, nivel as NivelConteudo, Number(id)).subscribe({
      next: () => {
        this.escolha.reset('');
        this.mensagem.set('Conteúdo vinculado.');
        this.recarregarVinculos();
      },
      error: (e: unknown) => this.erro.set(mensagemDeErro(e, 'Não foi possível vincular o conteúdo.')),
    });
  }

  desvincular(vinculo: VinculoConteudo): void {
    this.mensagem.set(null);
    this.erro.set(null);
    this.catalogo.desvincular(this.preparacaoId, vinculo.id).subscribe({
      next: () => {
        this.mensagem.set('Conteúdo removido desta preparação.');
        this.recarregarVinculos();
      },
      error: (e: unknown) => this.erro.set(mensagemDeErro(e, 'Não foi possível remover o conteúdo.')),
    });
  }

  private recarregarVinculos(): void {
    this.catalogo.listarVinculos(this.preparacaoId).subscribe({
      next: (lista) => this.vinculos.set(lista),
      error: (e: unknown) => this.erro.set(mensagemDeErro(e, 'Não foi possível atualizar a lista.')),
    });
  }
}

/** Achata a árvore em opções de seleção, cada uma com seu caminho completo. */
function montarOpcoes(arvore: DisciplinaArvore[]): OpcaoItem[] {
  const opcoes: OpcaoItem[] = [];
  for (const d of arvore) {
    opcoes.push({ valor: `DISCIPLINA:${d.id}`, rotulo: d.nome });
    for (const t of d.topicos) {
      opcoes.push({ valor: `TOPICO:${t.id}`, rotulo: `${d.nome} › ${t.nome}` });
      for (const s of t.subtopicos) {
        opcoes.push({ valor: `SUBTOPICO:${s.id}`, rotulo: `${d.nome} › ${t.nome} › ${s.nome}` });
      }
    }
  }
  return opcoes;
}
