import { Component, computed, inject, signal } from '@angular/core';
import { NgTemplateOutlet } from '@angular/common';
import { Observable } from 'rxjs';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';

import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { CatalogoApi, ImpactoExclusao, NivelCatalogo } from './catalogo-api';
import { DisciplinaArvore, NivelConteudo, OrigemItem, PreparacaoOrigem } from './modelos';
import { hexDaCor } from '../cadastro/cores';

const MAX = 200;

/**
 * Catálogo de conteúdos: disciplinas, tópicos e subtópicos.
 * Os três formulários criam um nível de cada vez; a árvore é recarregada depois de cada criação.
 */
@Component({
  selector: 'app-catalogo-arvore',
  imports: [
    NgTemplateOutlet,
    MatExpansionModule,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
  ],
  templateUrl: './catalogo-arvore.html',
  styleUrl: './catalogo-arvore.scss',
})
export class CatalogoArvore {
  private readonly api = inject(CatalogoApi);

  readonly arvore = signal<DisciplinaArvore[]>([]);
  readonly origens = signal<OrigemItem[]>([]);
  readonly hexDaCor = hexDaCor;

  /** Origens indexadas por nível e id, para consulta rápida na árvore. */
  private readonly origensPorItem = computed(() =>
    new Map(this.origens().map((o) => [`${o.nivel}:${o.itemId}`, o.preparacoes])),
  );
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);

  /** Item em edição, identificado por nivel:id. */
  readonly editando = signal<string | null>(null);
  readonly formEdicao = new FormGroup({
    nome: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(200)] }),
    descricao: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(1000)] }),
  });
  /** Item aguardando confirmação de exclusão, com o impacto já calculado pelo servidor. */
  readonly excluindo = signal<{ chave: string; nivel: NivelCatalogo; id: number; impacto: ImpactoExclusao } | null>(null);
  readonly chaveDe = chaveDe;

  /** Lista plana de tópicos, para o select do formulário de subtópico. */
  readonly topicosPlanos = computed(() =>
    this.arvore().flatMap((d) => d.topicos.map((t) => ({
      id: t.id,
      rotulo: `${d.nome} › ${t.nome}`,
    }))),
  );

  readonly formDisciplina = new FormGroup({
    nome: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(MAX)] }),
  });

  readonly formTopico = new FormGroup({
    disciplinaId: new FormControl<number | null>(null, { validators: [Validators.required] }),
    nome: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(MAX)] }),
    descricao: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(1000)] }),
  });

  readonly formSubtopico = new FormGroup({
    topicoId: new FormControl<number | null>(null, { validators: [Validators.required] }),
    nome: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(MAX)] }),
  });

  constructor() {
    this.carregar();
    this.carregarOrigens();
  }

  /** Preparações de onde o item veio. Itens sem origem não têm tags. */
  etiquetas(nivel: NivelConteudo, id: number): PreparacaoOrigem[] {
    return this.origensPorItem().get(`${nivel}:${id}`) ?? [];
  }

  private carregarOrigens(): void {
    this.api.listarOrigens().subscribe({
      next: (lista) => this.origens.set(lista),
      error: () => this.origens.set([]),
    });
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.listarArvore().subscribe({
      next: (lista) => {
        this.arvore.set(lista);
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar o catálogo.'));
        this.carregando.set(false);
      },
    });
  }

  iniciarEdicao(nivel: NivelCatalogo, id: number, nome: string, descricao: string | null): void {
    this.excluindo.set(null);
    this.editando.set(chaveDe(nivel, id));
    this.formEdicao.reset({ nome, descricao: descricao ?? '' });
  }

  cancelarEdicao(): void {
    this.editando.set(null);
  }

  salvarEdicao(nivel: NivelCatalogo, id: number): void {
    if (this.formEdicao.invalid) {
      this.formEdicao.markAllAsTouched();
      return;
    }
    const v = this.formEdicao.getRawValue();
    const corpo = nivel === 'topicos' ? { nome: v.nome.trim(), descricao: v.descricao } : { nome: v.nome.trim() };
    this.api.renomearItem(nivel, id, corpo).subscribe({
      next: () => {
        this.editando.set(null);
        this.mensagem.set('Item atualizado.');
        this.carregar();
      },
      error: (e: unknown) => this.erro.set(mensagemDeErro(e, 'Não foi possível salvar as alterações.')),
    });
  }

  /** Calcula o impacto antes de pedir confirmação: quais preparações perdem o item. */
  pedirExclusao(nivel: NivelCatalogo, id: number): void {
    this.editando.set(null);
    this.erro.set(null);
    this.api.impactoExclusao(nivel, id).subscribe({
      next: (impacto) => this.excluindo.set({ chave: chaveDe(nivel, id), nivel, id, impacto }),
      error: (e: unknown) => this.erro.set(mensagemDeErro(e, 'Não foi possível calcular o impacto da exclusão.')),
    });
  }

  cancelarExclusao(): void {
    this.excluindo.set(null);
  }

  confirmarExclusao(): void {
    const ex = this.excluindo();
    if (!ex) {
      return;
    }
    this.api.excluirItem(ex.nivel, ex.id).subscribe({
      next: () => {
        this.excluindo.set(null);
        this.mensagem.set('Item excluído.');
        this.carregar();
      },
      error: (e: unknown) => this.erro.set(mensagemDeErro(e, 'Não foi possível excluir o item.')),
    });
  }

  salvarDisciplina(): void {
    if (this.formDisciplina.invalid) {
      this.formDisciplina.markAllAsTouched();
      return;
    }
    const nome = this.formDisciplina.getRawValue().nome.trim();
    this.executar(
      this.api.criarDisciplina(nome),
      'Disciplina criada.',
      () => this.formDisciplina.reset({ nome: '' }),
    );
  }

  salvarTopico(): void {
    if (this.formTopico.invalid) {
      this.formTopico.markAllAsTouched();
      return;
    }
    const { disciplinaId, nome, descricao } = this.formTopico.getRawValue();
    this.executar(
      this.api.criarTopico(disciplinaId!, nome.trim(), descricao),
      'Tópico criado.',
      () => this.formTopico.reset({ disciplinaId: null, nome: '', descricao: '' }),
    );
  }

  salvarSubtopico(): void {
    if (this.formSubtopico.invalid) {
      this.formSubtopico.markAllAsTouched();
      return;
    }
    const { topicoId, nome } = this.formSubtopico.getRawValue();
    this.executar(
      this.api.criarSubtopico(topicoId!, nome.trim()),
      'Subtópico criado.',
      () => this.formSubtopico.reset({ topicoId: null, nome: '' }),
    );
  }

  private executar<T>(operacao: Observable<T>, sucesso: string, aoConcluir: () => void): void {
    this.mensagem.set(null);
    this.erro.set(null);
    operacao.subscribe({
      next: () => {
        aoConcluir();
        this.mensagem.set(sucesso);
        this.carregar();
      },
      error: (e: unknown) => this.erro.set(mensagemDeErro(e, 'Não foi possível salvar.')),
    });
  }
}

/** Chave do item na tela: nível e id. */
export function chaveDe(nivel: NivelCatalogo, id: number): string {
  return `${nivel}:${id}`;
}
