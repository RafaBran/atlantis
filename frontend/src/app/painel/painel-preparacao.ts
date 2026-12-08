import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { switchMap } from 'rxjs';

import { CadastroApi } from '../cadastro/cadastro-api';
import { mensagemDeErro } from '../cadastro/preparacoes-lista';
import { ExtracaoApi } from '../extracao/extracao-api';
import { ExtracaoResumo, OcorrenciasPreparacao } from '../extracao/modelos';
import { EditarPreparacaoDialog } from './editar-preparacao-dialog';
import { PainelApi } from './painel-api';
import { EditalResumo, PainelResposta } from './modelos';

/**
 * Central de comando de uma preparação: situação, conteúdos, cargos do concurso,
 * próximas ações e editais enviados. Trocar de cargo é abrir a preparação de outro cargo (D25).
 */
@Component({
  selector: 'app-painel-preparacao',
  imports: [
    MatExpansionModule,
    ReactiveFormsModule,
    RouterLink,
    DatePipe,
    DecimalPipe,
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
  private readonly extracaoApi = inject(ExtracaoApi);

  readonly painel = signal<PainelResposta | null>(null);
  readonly editais = signal<EditalResumo[]>([]);
  readonly extracoes = signal<ExtracaoResumo[]>([]);
  readonly ocorrencias = signal<OcorrenciasPreparacao | null>(null);
  readonly extraindo = signal<number | null>(null);
  readonly erroExtracao = signal<string | null>(null);
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);
  readonly mensagem = signal<string | null>(null);
  readonly salvandoCargo = signal(false);
  readonly identificandoCargos = signal(false);
  readonly cargosIdentificados = signal<string[] | null>(null);

  /** Cargos identificados que ainda não existem neste concurso. */
  readonly cargosDisponiveis = computed(() => {
    const lista = this.cargosIdentificados();
    const p = this.painel();
    if (!lista || !p) {
      return [];
    }
    const existentes = new Set(p.cargos.map((c) => normalizarNome(c.nome)));
    return lista.filter((nome) => !existentes.has(normalizarNome(nome)));
  });
  readonly enviandoEdital = signal(false);
  readonly erroEdital = signal<string | null>(null);
  readonly arquivoEscolhido = signal<File | null>(null);

  private readonly dialog = inject(MatDialog);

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
    this.erroEdital.set(null);
    this.arquivoEscolhido.set(null);
    this.painelApi.buscar(preparacaoId).subscribe({
      next: (p) => {
        this.painel.set(p);
        this.carregando.set(false);
        this.recarregarEditais(preparacaoId);
        this.recarregarExtracoes(preparacaoId);
      },
      error: (e: unknown) => {
        this.painel.set(null);
        this.erro.set(mensagemDeErro(e, 'Não foi possível carregar a preparação.'));
        this.carregando.set(false);
      },
    });
  }

  /** Abre o modal de edição. Se algo foi salvo, recarrega a preparação e mostra o aviso. */
  editarDados(): void {
    const p = this.painel();
    if (!p) {
      return;
    }
    this.dialog.open(EditarPreparacaoDialog, { data: p.preparacao, width: '560px' })
      .afterClosed()
      .subscribe((salvo) => {
        if (salvo) {
          this.carregar(p.preparacao.id);
          this.mensagem.set('Dados da preparação salvos.');
        }
      });
  }

  selecionarArquivo(evento: Event): void {
    const entrada = evento.target as HTMLInputElement;
    this.erroEdital.set(null);
    this.arquivoEscolhido.set(entrada.files?.[0] ?? null);
  }

  enviarEdital(): void {
    const p = this.painel();
    const arquivo = this.arquivoEscolhido();
    if (!p || !arquivo) {
      this.erroEdital.set('Escolha um arquivo PDF antes de enviar.');
      return;
    }
    this.enviandoEdital.set(true);
    this.erroEdital.set(null);
    this.mensagem.set(null);
    this.painelApi.enviarEdital(p.preparacao.id, arquivo).subscribe({
      next: (criado) => {
        this.enviandoEdital.set(false);
        this.arquivoEscolhido.set(null);
        this.mensagem.set(`Edital enviado como versão ${criado.numero}.`);
        this.recarregarEditais(p.preparacao.id);
      },
      error: (e: unknown) => {
        this.enviandoEdital.set(false);
        this.erroEdital.set(mensagemDeErro(e, 'Não foi possível enviar o edital.'));
      },
    });
  }

  /** Apaga uma versão do edital, depois de confirmação. Versões com estrutura aprovada são recusadas pelo servidor. */
  apagarEdital(edital: EditalResumo): void {
    const p = this.painel();
    if (!p) {
      return;
    }
    if (!confirm(`Apagar a versão ${edital.numero} do edital (${edital.nomeArquivo})? Esta ação não pode ser desfeita.`)) {
      return;
    }
    this.erroEdital.set(null);
    this.mensagem.set(null);
    this.painelApi.apagarEdital(p.preparacao.id, edital.numero).subscribe({
      next: () => {
        this.mensagem.set(`Versão ${edital.numero} do edital apagada.`);
        this.recarregarEditais(p.preparacao.id);
      },
      error: (e: unknown) => this.erroEdital.set(mensagemDeErro(e, 'Não foi possível apagar o edital.')),
    });
  }

  urlArquivo(numero: number): string {
    return this.painelApi.urlArquivo(this.painel()!.preparacao.id, numero);
  }

  /** Cria o cargo no concurso atual e a preparação pré-edital dele, depois abre a nova preparação. */
  adicionarCargo(): void {
    if (this.novoCargo.invalid) {
      this.novoCargo.markAsTouched();
      return;
    }
    this.criarCargo(this.novoCargo.value.trim(), () => this.novoCargo.reset(''));
  }

  /** Cria o cargo identificado no edital. */
  adicionarCargoIdentificado(nome: string): void {
    this.criarCargo(nome);
  }

  private criarCargo(nome: string, aoCriar?: () => void): void {
    const p = this.painel();
    if (!p) {
      return;
    }
    this.salvandoCargo.set(true);
    this.erro.set(null);
    this.cadastro.criarCargo(p.preparacao.concursoId, nome).pipe(
      switchMap((cargo) => this.cadastro.criarPreparacao(cargo.id, 'PRE_EDITAL')),
    ).subscribe({
      next: (nova) => {
        this.salvandoCargo.set(false);
        aoCriar?.();
        this.router.navigate(['/preparacoes', nova.id]);
      },
      error: (e: unknown) => {
        this.salvandoCargo.set(false);
        this.erro.set(mensagemDeErro(e, 'Não foi possível adicionar o cargo.'));
      },
    });
  }

  /** Lê o edital mais recente e lista os cargos que ele menciona. */
  identificarCargos(novamente = false): void {
    const edital = this.editais()[0];
    if (!edital) {
      this.erro.set('Envie o edital antes de identificar os cargos.');
      return;
    }
    this.identificandoCargos.set(true);
    this.erro.set(null);
    this.extracaoApi.identificarCargos(edital.id, novamente).subscribe({
      next: (nomes) => {
        this.cargosIdentificados.set(nomes);
        this.identificandoCargos.set(false);
      },
      error: (e: unknown) => {
        this.identificandoCargos.set(false);
        this.erro.set(mensagemDeErro(e, 'Não foi possível identificar os cargos do edital.'));
      },
    });
  }

  /** Pede à IA a estrutura do edital e abre a tela de revisão da proposta. */
  extrairEstrutura(edital: EditalResumo): void {
    this.extraindo.set(edital.id);
    this.erroExtracao.set(null);
    this.extracaoApi.extrair(edital.id, this.painel()?.preparacao.cargo ?? null).subscribe({
      next: (detalhe) => {
        this.extraindo.set(null);
        this.router.navigate(['/extracoes', detalhe.id]);
      },
      error: (e: unknown) => {
        this.extraindo.set(null);
        this.erroExtracao.set(mensagemDeErro(e, 'Não foi possível extrair a estrutura do edital.'));
      },
    });
  }

  private recarregarExtracoes(preparacaoId: number): void {
    this.extracaoApi.listarDaPreparacao(preparacaoId).subscribe({
      next: (lista) => this.extracoes.set(lista),
      error: () => this.extracoes.set([]),
    });
    this.extracaoApi.ocorrenciasDaPreparacao(preparacaoId).subscribe({
      next: (o) => this.ocorrencias.set(o),
      error: () => this.ocorrencias.set(null),
    });
  }

  /** Mostra os cargos já salvos do edital mais recente, sem chamar a IA. */
  private carregarCargosSalvos(): void {
    const edital = this.editais()[0];
    if (!edital) {
      this.cargosIdentificados.set(null);
      return;
    }
    this.extracaoApi.cargosSalvos(edital.id).subscribe({
      next: (nomes) => this.cargosIdentificados.set(nomes.length > 0 ? nomes : null),
      error: () => this.cargosIdentificados.set(null),
    });
  }

  private recarregarEditais(preparacaoId: number): void {
    this.painelApi.listarEditais(preparacaoId).subscribe({
      next: (lista) => {
        this.editais.set(lista);
        this.carregarCargosSalvos();
      },
      error: (e: unknown) => this.erroEdital.set(mensagemDeErro(e, 'Não foi possível listar os editais.')),
    });
  }
}

function normalizarNome(nome: string): string {
  return nome.trim().toLocaleLowerCase('pt-BR');
}
