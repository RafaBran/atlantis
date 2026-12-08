import { Routes } from '@angular/router';

import { PreparacoesLista } from './cadastro/preparacoes-lista';

// A página inicial carrega de imediato; as demais são carregadas sob demanda.
export const routes: Routes = [
  { path: '', component: PreparacoesLista },
  {
    path: 'nova',
    loadComponent: () => import('./cadastro/nova-preparacao').then((m) => m.NovaPreparacao),
  },
  {
    path: 'catalogo',
    loadComponent: () => import('./catalogo/catalogo-arvore').then((m) => m.CatalogoArvore),
  },
  {
    path: 'preparacoes/:id',
    loadComponent: () => import('./painel/painel-preparacao').then((m) => m.PainelPreparacao),
  },
  {
    path: 'preparacoes/:id/conteudos',
    loadComponent: () => import('./catalogo/preparacao-conteudos').then((m) => m.PreparacaoConteudos),
  },
  {
    path: 'preparacoes/:id/comparacao',
    loadComponent: () => import('./comparacao/comparacao-revisao').then((m) => m.ComparacaoRevisao),
  },
  {
    path: 'vinculos/:id/estudo',
    loadComponent: () => import('./estudo/estudo-item').then((m) => m.EstudoItemPagina),
  },
  {
    path: 'vinculos/:id/pratica',
    loadComponent: () => import('./pratica/pratica-item').then((m) => m.PraticaItemPagina),
  },
  {
    path: 'extracoes/:id',
    loadComponent: () => import('./extracao/extracao-revisao').then((m) => m.ExtracaoRevisao),
  },
  { path: '**', redirectTo: '' },
];
