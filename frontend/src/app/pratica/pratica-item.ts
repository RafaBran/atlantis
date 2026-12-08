import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { Observable } from 'rxjs';

import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { PraticaApi } from './pratica-api';
import { PraticaItem, QuestaoResposta, ResultadoTentativa, TipoQuestao } from './modelos';

const LETRAS_MC = ['A', 'B', 'C', 'D', 'E'];

/**
 * Prática de um item: cartões de estudo e questões. Itens sugeridos pela IA só são usados
 * depois que você aceita. Respostas ficam registradas para acompanhar o desempenho.
 */
@Component({
  selector: 'app-pratica-item',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
  ],
  templateUrl: './pratica-item.html',
  styleUrl: './pratica-item.scss',
})
export class PraticaItemPagina {
  private readonly rota = inject(ActivatedRoute);
  private readonly api = inject(PraticaApi);

  readonly vinculoId = Number(this.rota.snapshot.paramMap.get('id'));
  readonly letrasMc = LETRAS_MC;

  readonly item = signal<PraticaItem | null>(null);
  readonly carregando = signal(false);
  readonly ocupado = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);
  readonly respostas = signal<Record<number, ResultadoTentativa>>({});

  readonly flashcardsAceitos = computed(() => this.item()?.flashcards.filter((f) => f.situacao === 'ACEITO') ?? []);
  readonly flashcardsSugeridos = computed(() => this.item()?.flashcards.filter((f) => f.situacao === 'SUGERIDO') ?? []);
  readonly questoesAceitas = computed(() => this.item()?.questoes.filter((q) => q.situacao === 'ACEITA') ?? []);
  readonly questoesSugeridas = computed(() => this.item()?.questoes.filter((q) => q.situacao === 'SUGERIDA') ?? []);

  readonly frente = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(500)] });
  readonly verso = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(1000)] });

  readonly enunciado = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(4000)] });
  readonly tipo = new FormControl<TipoQuestao>('MULTIPLA_ESCOLHA', { nonNullable: true });
  readonly textoPor: Record<string, FormControl<string>> = {
    A: new FormControl('', { nonNullable: true }),
    B: new FormControl('', { nonNullable: true }),
    C: new FormControl('', { nonNullable: true }),
    D: new FormControl('', { nonNullable: true }),
    E: new FormControl('', { nonNullable: true }),
  };
  readonly correta = new FormControl('A', { nonNullable: true });

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.api.detalhe(this.vinculoId).subscribe({
      next: (i) => {
        this.item.set(i);
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar a prática.'));
        this.carregando.set(false);
      },
    });
  }

  alternativasDoTipo(): string[] {
    return this.tipo.value === 'CERTO_ERRADO' ? ['C', 'E'] : LETRAS_MC;
  }

  criarFlashcard(): void {
    if (this.frente.invalid || this.verso.invalid) {
      this.frente.markAsTouched();
      this.verso.markAsTouched();
      return;
    }
    this.executar(this.api.criarFlashcard(this.vinculoId, this.frente.value.trim(), this.verso.value.trim()),
      'Cartão criado.', () => this.frente.reset(''), () => this.verso.reset(''));
  }

  gerarFlashcards(): void {
    this.executar(this.api.gerarFlashcards(this.vinculoId), 'Cartões sugeridos. Revise antes de usar.');
  }

  decidirFlashcard(id: number, aceitar: boolean): void {
    this.executar(this.api.decidirFlashcard(this.vinculoId, id, aceitar), aceitar ? 'Cartão aceito.' : 'Cartão descartado.');
  }

  criarQuestao(): void {
    if (this.enunciado.invalid) {
      this.enunciado.markAsTouched();
      return;
    }
    const alternativas = this.alternativasDoTipo().map((letra) => ({
      letra,
      texto: this.textoPor[letra].value.trim(),
      correta: letra === this.correta.value,
    }));
    this.executar(
      this.api.criarQuestao(this.vinculoId, this.enunciado.value.trim(), this.tipo.value, alternativas),
      'Questão criada.',
      () => {
        this.enunciado.reset('');
        LETRAS_MC.forEach((l) => this.textoPor[l].reset(''));
        this.correta.reset('A');
      },
    );
  }

  gerarQuestoes(): void {
    this.executar(this.api.gerarQuestoes(this.vinculoId), 'Questões sugeridas. Revise antes de usar.');
  }

  decidirQuestao(id: number, aceitar: boolean): void {
    this.executar(this.api.decidirQuestao(this.vinculoId, id, aceitar), aceitar ? 'Questão aceita.' : 'Questão descartada.');
  }

  responder(questao: QuestaoResposta, letra: string): void {
    this.ocupado.set(true);
    this.erro.set(null);
    this.api.responder(this.vinculoId, questao.id, letra).subscribe({
      next: (r) => {
        this.respostas.update((m) => ({ ...m, [questao.id]: r }));
        this.ocupado.set(false);
        this.carregar();
      },
      error: (e: unknown) => {
        this.ocupado.set(false);
        this.erro.set(mensagemDeErro(e, 'Não foi possível registrar a resposta.'));
      },
    });
  }

  resultadoDe(questaoId: number): ResultadoTentativa | undefined {
    return this.respostas()[questaoId];
  }

  private executar(
    operacao: Observable<PraticaItem>,
    sucesso: string,
    ...aoConcluir: Array<() => void>
  ): void {
    this.ocupado.set(true);
    this.erro.set(null);
    this.mensagem.set(null);
    operacao.subscribe({
      next: (i) => {
        aoConcluir.forEach((f) => f());
        this.item.set(i);
        this.ocupado.set(false);
        this.mensagem.set(sucesso);
      },
      error: (e: unknown) => {
        this.ocupado.set(false);
        this.erro.set(mensagemDeErro(e, 'Não foi possível concluir a ação.'));
      },
    });
  }
}
