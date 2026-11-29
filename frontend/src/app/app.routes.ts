import { Routes } from '@angular/router';

import { PreparacoesLista } from './cadastro/preparacoes-lista';
import { NovaPreparacao } from './cadastro/nova-preparacao';

export const routes: Routes = [
  { path: '', component: PreparacoesLista },
  { path: 'nova', component: NovaPreparacao },
  { path: '**', redirectTo: '' },
];
