import { Routes } from '@angular/router';

import { PreparacoesLista } from './cadastro/preparacoes-lista';
import { NovaPreparacao } from './cadastro/nova-preparacao';
import { CatalogoArvore } from './catalogo/catalogo-arvore';
import { PreparacaoConteudos } from './catalogo/preparacao-conteudos';

export const routes: Routes = [
  { path: '', component: PreparacoesLista },
  { path: 'nova', component: NovaPreparacao },
  { path: 'catalogo', component: CatalogoArvore },
  { path: 'preparacoes/:id', component: PreparacaoConteudos },
  { path: '**', redirectTo: '' },
];
