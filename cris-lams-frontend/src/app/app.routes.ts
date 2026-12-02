import { Routes } from '@angular/router';
import { adminGuard, authGuard, guestGuard } from './core/auth.guard';

const resource = () => import('./pages/resource-page').then((m) => m.ResourcePage);

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    title: 'Sign in - CRIS Land Asset Management',
    loadComponent: () => import('./pages/login').then((m) => m.Login),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'overview' },
      {
        path: 'overview',
        title: 'Overview - CRIS Land Asset Management',
        loadComponent: () => import('./pages/dashboard').then((m) => m.Dashboard),
      },
      { path: 'land-assets', title: 'Land assets - CRIS LAMS', data: { resource: 'land-assets' }, loadComponent: resource },
      { path: 'vacant-lands', title: 'Vacant land - CRIS LAMS', data: { resource: 'vacant-lands' }, loadComponent: resource },
      { path: 'encroachments', title: 'Encroachments - CRIS LAMS', data: { resource: 'encroachments' }, loadComponent: resource },
      {
        path: 'land-acquisitions',
        title: 'Acquisitions - CRIS LAMS',
        data: { resource: 'land-acquisitions' },
        loadComponent: resource,
      },
      { path: 'wayleaves', title: 'Wayleaves - CRIS LAMS', data: { resource: 'wayleaves' }, loadComponent: resource },
      {
        path: 'lsps-reports',
        title: 'LSPS reports - CRIS LAMS',
        loadComponent: () => import('./pages/lsps-reports').then((m) => m.LspsReports),
      },
      {
        path: 'documents',
        title: 'Documents - CRIS LAMS',
        loadComponent: () => import('./pages/documents').then((m) => m.Documents),
      },
      {
        path: 'gis-map',
        title: 'Map and boundaries - CRIS LAMS',
        loadComponent: () => import('./pages/gis-map').then((m) => m.GisMap),
      },
      {
        path: 'employees',
        title: 'Employees - CRIS LAMS',
        canActivate: [adminGuard],
        loadComponent: () => import('./pages/employees').then((m) => m.Employees),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
