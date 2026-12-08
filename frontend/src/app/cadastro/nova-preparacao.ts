import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Observable, map, of, switchMap } from 'rxjs';

import { CORES_PREPARACAO, CorPreparacao } from './cores';
import { mensagemDeErro } from './preparacoes-lista';
import { CadastroApi } from './cadastro-api';
import { NomeResposta } from './modelos';

const NOME_MAXIMO = 200;

/**
 * Cadastro de preparação pré-edital: órgão, concurso e cargo.
 *
 * O órgão é reutilizado quando já existe. As regras (nomes únicos, uma preparação
 * por cargo) são validadas pelo backend, e a mensagem dele aparece no formulário.
 */
@Component({
  selector: 'app-nova-preparacao',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './nova-preparacao.html',
  styleUrl: './nova-preparacao.scss',
})
export class NovaPreparacao {
  private readonly api = inject(CadastroApi);
  private readonly router = inject(Router);

  readonly form = new FormGroup({
    orgao: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(NOME_MAXIMO)],
    }),
    concurso: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(NOME_MAXIMO)],
    }),
    cargo: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(NOME_MAXIMO)],
    }),
  });

  readonly cores = CORES_PREPARACAO;
  /** null = o sistema escolhe a cor menos usada. */
  readonly corEscolhida = signal<CorPreparacao | null>(null);
  readonly enviando = signal(false);
  readonly erro = signal<string | null>(null);

  enviar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { orgao, concurso, cargo } = this.form.getRawValue();
    this.enviando.set(true);
    this.erro.set(null);

    this.obterOuCriarOrgao(orgao.trim()).pipe(
      switchMap((o) => this.api.criarConcurso(concurso.trim(), o.id)),
      switchMap((c) => this.api.criarCargo(c.id, cargo.trim())),
      switchMap((g) => this.api.criarPreparacao(g.id, 'PRE_EDITAL', this.corEscolhida())),
    ).subscribe({
      next: () => this.router.navigate(['/']),
      error: (e: unknown) => {
        this.erro.set(mensagemDeErro(e, 'Não foi possível salvar a preparação.'));
        this.enviando.set(false);
      },
    });
  }

  /** Reutiliza o órgão com o mesmo nome, se existir; caso contrário, cria. */
  private obterOuCriarOrgao(nome: string): Observable<NomeResposta> {
    return this.api.listarOrgaos().pipe(
      map((lista) => lista.find((o) => o.nome === nome)),
      switchMap((existente) => (existente ? of(existente) : this.api.criarOrgao(nome))),
    );
  }
}
