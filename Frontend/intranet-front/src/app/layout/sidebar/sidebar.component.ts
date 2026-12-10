import { Component, inject, Input, OnInit } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { CurrentUser } from '../../core/models/auth.models';

@Component({
  selector: 'app-sidebar',
  imports: [
      RouterLink,
      RouterLinkActive
  ],
  templateUrl: './sidebar.component.html',
  styleUrl: './sidebar.component.scss'
})
export class SidebarComponent {

  @Input() collapsed = false;

  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  
  currentUser: CurrentUser | null = null;
  
  ngOnInit(): void {
    const user = this.authService.getCurrentUser()
      .subscribe({
        next: (user) => {
          this.currentUser = user;
      }
      });
  }


  logout(): void {
    
    this.authService.logout();
    this.router.navigate(['/login']); 
  }

  hasPermission(permission: string): boolean {
    return this.authService.hasPermission(permission);
  }

  hasAnyPermission(...permissions: string[]): boolean {
    return this.authService.hasAnyPermission(...permissions);
  }

  canAccessOperations(): boolean { return this.hasPermission('OPERATIONS.VIEW'); }

  private expandedSection: 'configuracion' | 'aprendizaje' | 'operaciones' | 'reportes' | null = null;

  get aprendizajeExpanded(): boolean { return this.expandedSection === 'aprendizaje'; }
  get operacionesExpanded(): boolean { return this.expandedSection === 'operaciones'; }
  get reportesExpanded(): boolean { return this.expandedSection === 'reportes'; }
  get configuracionExpanded(): boolean { return this.expandedSection === 'configuracion'; }

  private toggleSection(section: 'configuracion' | 'aprendizaje' | 'operaciones' | 'reportes'): void {
    this.expandedSection = this.expandedSection === section ? null : section;
  }

  toggleAprendizaje(): void { this.toggleSection('aprendizaje'); }
  toggleOperaciones(): void { this.toggleSection('operaciones'); }
  toggleReportes(): void { this.toggleSection('reportes'); }
  toggleConfiguracion(): void { this.toggleSection('configuracion'); }

  /** Resalta el encabezado de la lista cuando alguna de sus rutas está activa. */
  isSectionActive(section: 'configuracion' | 'aprendizaje' | 'operaciones' | 'reportes'): boolean {
    const path = this.router.url.split(/[?#]/, 1)[0].replace(/\/$/, '') || '/';
    const routes: Record<typeof section, string[]> = {
      configuracion: ['/vehicles', '/roles', '/users', '/clients', '/locations', '/warehouses', '/cargo-types', '/rates', '/drivers', '/requirement-catalog'],
      aprendizaje: ['/dashboard', '/courses', '/learning', '/questions', '/certificates', '/my-evaluations'],
      operaciones: ['/operations', '/status-catalog', '/scheduling'],
      reportes: ['/reports/audit']
    };
    return routes[section].some(route => path === route || path.startsWith(route + '/'));
  }

}
