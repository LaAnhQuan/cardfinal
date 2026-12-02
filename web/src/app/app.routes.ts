import { Routes } from '@angular/router';
import { QuayComponent } from './quay/quay.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'quay' },
  { path: 'quay', component: QuayComponent, title: 'Quầy – Thẻ sạc xe điện' },
  { path: '**', redirectTo: 'quay' },
];
