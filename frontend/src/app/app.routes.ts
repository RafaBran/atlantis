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
    path: 'extracoes/:id',
    loadComponent: () => import('./extracao/extracao-revisao').then((m) => m.ExtracaoRevisao),
  },
  { path: '**', redirectTo: '' },
];
