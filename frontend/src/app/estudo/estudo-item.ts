import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Observable } from 'rxjs';

import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { EstudoApi } from './estudo-api';
import { EstudoItem } from './modelos';

/**
 * Estudo de um item: texto do edital, anotações, materiais e rascunhos da IA.
 * Rascunhos são sempre marcados como gerados por IA e só entram nas anotações se você aceitar.
 */
@Component({
  selector: 'app-estudo-item',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './estudo-item.html',
  styleUrl: './estudo-item.scss',
})
export class EstudoItemPagina {
  private readonly rota = inject(ActivatedRoute);
  private readonly api = inject(EstudoApi);

  readonly vinculoId = Number(this.rota.snapshot.paramMap.get('id'));

  readonly item = signal<EstudoItem | null>(null);
  readonly carregando = signal(false);
  readonly ocupado = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);

  readonly nota = new FormControl('', { nonNullable: true, validators: [Validators.maxLength(20000)] });
  readonly materialTitulo = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(200)] });
  readonly materialUrl = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(2000)] });
  readonly materialObs = new FormControl('', { nonNullable: true, validators: [Validators.maxLength(1000)] });

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.api.detalhe(this.vinculoId).subscribe({
      next: (i) => {
        this.item.set(i);
        this.nota.setValue(i.nota ?? '');
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar o item.'));
        this.carregando.set(false);
      },
    });
  }

  salvarNota(): void {
    this.executar(this.api.salvarNota(this.vinculoId, this.nota.value), 'Anotações salvas.');
  }

  alternarEstudado(): void {
    const atual = this.item();
    if (!atual) return;
    this.executar(
      this.api.marcarEstudado(this.vinculoId, !atual.estudadoEm),
      atual.estudadoEm ? 'Marcação de estudado removida.' : 'Marcado como estudado.',
    );
  }

  adicionarMaterial(): void {
    if (this.materialTitulo.invalid || this.materialUrl.invalid) {
      this.materialTitulo.markAsTouched();
      this.materialUrl.markAsTouched();
      return;
    }
    const obs = this.materialObs.value.trim() || null;
    this.executar(
      this.api.adicionarMaterial(this.vinculoId, this.materialTitulo.value.trim(), this.materialUrl.value.trim(), obs),
      'Material adicionado.',
      () => {
        this.materialTitulo.reset('');
        this.materialUrl.reset('');
        this.materialObs.reset('');
      },
    );
  }

  removerMaterial(materialId: number): void {
    this.executar(this.api.removerMaterial(this.vinculoId, materialId), 'Material removido.');
  }

  gerarRascunho(): void {
    this.executar(this.api.gerarRascunho(this.vinculoId), 'Rascunho gerado. Revise antes de aceitar.');
  }

  decidirRascunho(rascunhoId: number, aceitar: boolean): void {
    this.executar(
      this.api.decidirRascunho(this.vinculoId, rascunhoId, aceitar),
      aceitar ? 'Rascunho aceito e incluído nas anotações.' : 'Rascunho descartado.',
    );
  }

  private executar(
    operacao: Observable<EstudoItem>,
    sucesso: string,
    aoConcluir: () => void = () => undefined,
  ): void {
    this.ocupado.set(true);
    this.erro.set(null);
    this.mensagem.set(null);
    operacao.subscribe({
      next: (i) => {
        this.item.set(i);
        this.nota.setValue(i.nota ?? '');
        aoConcluir();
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
