import { Component, inject, input, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';

interface NavItem {
  label: string;
  path: string;
  tag: string;
  icon: string; // chemin SVG (viewBox 0 0 24 24)
}

@Component({
  selector: 'fp-sidebar',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.scss',
})
export class Sidebar {
  protected readonly auth = inject(AuthService);

  /** Ouverte sur mobile */
  readonly open = input(false);
  readonly navigate = output<void>();

  protected readonly items: NavItem[] = [
    { label: 'Tableau de bord', path: '/dashboard', tag: 'Vue', icon: 'M3 3h7v9H3zM14 3h7v5h-7zM14 12h7v9h-7zM3 16h7v5H3z' },
    { label: 'Entreprise & tiers', path: '/entreprise', tag: 'MS1', icon: 'M3 21h18M5 21V7l7-4 7 4v14M9 9h1M14 9h1M9 13h1M14 13h1M10 21v-4h4v4' },
    { label: 'Facturation', path: '/facturation', tag: 'MS2', icon: 'M6 2h9l5 5v15H6zM14 2v6h6M9 13h8M9 17h5' },
    { label: 'Trésorerie', path: '/tresorerie', tag: 'MS3', icon: 'M3 17l5-5 4 4 8-8M15 8h5v5' },
    { label: 'Risques', path: '/risques', tag: 'MS4', icon: 'M12 3l9 16H3zM12 10v4M12 17h.01' },
    { label: 'Notifications', path: '/notifications', tag: 'MS5', icon: 'M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10 21h4' },
  ];
}
