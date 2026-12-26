import { Component, OnInit, effect, inject, signal } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { Sidebar } from '../sidebar/sidebar';
import { AuthService, Role } from '../../core/auth/auth.service';
import { CompanyContext } from '../../core/company-context.service';
import { NotificationsApi } from '../../features/notifications/notifications.api';

/** Mise en page commune : barre latérale + barre du haut + page active. */
@Component({
  selector: 'fp-shell',
  imports: [RouterOutlet, RouterLink, Sidebar],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell implements OnInit {
  protected readonly auth = inject(AuthService);
  protected readonly context = inject(CompanyContext);
  protected readonly notifications = inject(NotificationsApi);

  protected readonly menuOpen = signal(false);

  constructor() {
    // Compteur de la cloche : rechargé quand l'entreprise courante change
    effect(() => {
      const companyId = this.context.companyId();
      if (companyId) {
        this.notifications.findAll(companyId).subscribe({ error: () => this.notifications.setCache([]) });
      }
    });
  }

  ngOnInit(): void {
    this.context.load();
  }

  protected toggleMenu(): void {
    this.menuOpen.update((v) => !v);
  }

  protected closeMenu(): void {
    this.menuOpen.set(false);
  }

  protected selectCompany(id: string): void {
    this.context.select(id || null);
  }

  protected switchRole(role: string): void {
    this.auth.switchDevRole(role as Role);
  }
}
