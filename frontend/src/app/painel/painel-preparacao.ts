import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { switchMap } from 'rxjs';

import { CadastroApi } from '../cadastro/cadastro-api';
import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { PainelApi } from './painel-api';
import { PainelResposta } from './modelos';

/**
 * Central de comando de uma preparação: situação, conteúdos, cargos do concurso e
 * próximas ações. Trocar de cargo é abrir a preparação de outro cargo (decisão D25).
 */
@Component({
  selector: 'app-painel-preparacao',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './painel-preparacao.html',
  styleUrl: './painel-preparacao.scss',
})
export class PainelPreparacao {
  private readonly rota = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly painelApi = inject(PainelApi);
  private readonly cadastro = inject(CadastroApi);

  readonly painel = signal<PainelResposta | null>(null);
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);
  readonly salvandoCargo = signal(false);

  readonly novoCargo = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.maxLength(200)],
  });

  constructor() {
    // paramMap: ao trocar de cargo, a mesma tela recebe outro ID e precisa recarregar.
    this.rota.paramMap.subscribe((params) => this.carregar(Number(params.get('id'))));
  }

  carregar(preparacaoId: number): void {
    this.carregando.set(true);
    this.erro.set(null);
    this.mensagem.set(null);
    this.painelApi.buscar(preparacaoId).subscribe({
      next: (p) => {
        this.painel.set(p);
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.painel.set(null);
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar a preparação.'));
        this.carregando.set(false);
      },
    });
  }

  /** Cria o cargo no concurso atual e a preparação pré-edital dele, depois abre a nova preparação. */
  adicionarCargo(): void {
    const p = this.painel();
    if (!p || this.novoCargo.invalid) {
      this.novoCargo.markAsTouched();
      return;
    }
    this.salvandoCargo.set(true);
    this.erro.set(null);
    this.cadastro.criarCargo(p.preparacao.concursoId, this.novoCargo.value.trim()).pipe(
      switchMap((cargo) => this.cadastro.criarPreparacao(cargo.id, 'PRE_EDITAL')),
    ).subscribe({
      next: (nova) => {
        this.salvandoCargo.set(false);
        this.novoCargo.reset('');
        this.router.navigate(['/preparacoes', nova.id]);
      },
      error: (e: unknown) => {
        this.salvandoCargo.set(false);
        this.erro.set(mensagemDeErro(e, 'Não foi possível adicionar o cargo.'));
      },
    });
  }
}
