import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  MAT_DIALOG_DATA,
  MatDialogActions,
  MatDialogClose,
  MatDialogContent,
  MatDialogRef,
  MatDialogTitle,
} from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Observable, of, switchMap } from 'rxjs';

import { AtualizacaoPreparacao, CadastroApi } from '../cadastro/cadastro-api';
import { CORES_PREPARACAO, CorPreparacao } from '../cadastro/cores';
import { Modalidade } from '../cadastro/modelos';
import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { PreparacaoResumo } from './modelos';

/**
 * Edição dos dados da preparação: órgão e concurso (compartilhados), cargo, modalidade e cor.
 * Fecha com `true` quando algo foi salvo, para a tela recarregar.
 */
@Component({
  selector: 'app-editar-preparacao-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogActions,
    MatDialogClose,
    MatDialogContent,
    MatDialogTitle,
    MatFormFieldModule,
    MatInputModule,
  ],
  templateUrl: './editar-preparacao-dialog.html',
  styleUrl: './editar-preparacao-dialog.scss',
})
export class EditarPreparacaoDialog {
  private readonly dados = inject<PreparacaoResumo>(MAT_DIALOG_DATA);
  private readonly ref = inject<MatDialogRef<EditarPreparacaoDialog, boolean>>(MatDialogRef);
  private readonly cadastro = inject(CadastroApi);

  readonly cores = CORES_PREPARACAO;
  readonly modalidades: { valor: Modalidade; rotulo: string }[] = [
    { valor: 'PRE_EDITAL', rotulo: 'Pré-edital' },
    { valor: 'POS_EDITAL', rotulo: 'Pós-edital' },
  ];
  readonly salvando = signal(false);
  readonly erroDados = signal<string | null>(null);

  readonly formDados = new FormGroup({
    orgao: new FormControl(this.dados.orgao, { nonNullable: true, validators: [Validators.required, Validators.maxLength(200)] }),
    concurso: new FormControl(this.dados.concurso, { nonNullable: true, validators: [Validators.required, Validators.maxLength(200)] }),
    cargo: new FormControl(this.dados.cargo, { nonNullable: true, validators: [Validators.required, Validators.maxLength(200)] }),
    modalidade: new FormControl<Modalidade>(this.dados.modalidade, { nonNullable: true }),
    cor: new FormControl<CorPreparacao>(this.dados.cor, { nonNullable: true }),
  });

  /** Envia só o que mudou: órgão e concurso primeiro (renomeações), depois a preparação. */
  salvar(): void {
    if (this.formDados.invalid) {
      this.formDados.markAllAsTouched();
      return;
    }
    const valores = this.formDados.getRawValue();
    const alteracoes: AtualizacaoPreparacao = {};
    if (valores.modalidade !== this.dados.modalidade) {
      alteracoes.modalidade = valores.modalidade;
    }
    if (valores.cor !== this.dados.cor) {
      alteracoes.cor = valores.cor;
    }
    if (valores.cargo.trim() !== this.dados.cargo) {
      alteracoes.cargo = valores.cargo.trim();
    }
    const orgaoNovo = valores.orgao.trim();
    const concursoNovo = valores.concurso.trim();
    const renomearOrgao = orgaoNovo !== this.dados.orgao;
    const renomearConcurso = concursoNovo !== this.dados.concurso;
    if (Object.keys(alteracoes).length === 0 && !renomearOrgao && !renomearConcurso) {
      this.ref.close(false);
      return;
    }

    this.salvando.set(true);
    this.erroDados.set(null);
    const orgao$: Observable<unknown> = renomearOrgao
      ? this.cadastro.atualizarOrgao(this.dados.orgaoId, orgaoNovo)
      : of(null);
    const concurso$: Observable<unknown> = renomearConcurso
      ? this.cadastro.atualizarConcurso(this.dados.concursoId, concursoNovo)
      : of(null);
    const preparacao$: Observable<unknown> = Object.keys(alteracoes).length > 0
      ? this.cadastro.atualizarPreparacao(this.dados.id, alteracoes)
      : of(null);
    orgao$.pipe(
      switchMap(() => concurso$),
      switchMap(() => preparacao$),
    ).subscribe({
      next: () => this.ref.close(true),
      error: (e: unknown) => {
        this.salvando.set(false);
        this.erroDados.set(mensagemDeErro(e, 'Não foi possível salvar os dados da preparação.'));
      },
    });
  }
}
