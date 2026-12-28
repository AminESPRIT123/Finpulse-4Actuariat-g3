import { Injectable, computed, signal } from '@angular/core';
import { environment } from '../../../environments/environment';
import { keycloak } from './keycloak';

export type Role = 'ADMIN' | 'COLLABORATEUR';

export interface AppUser {
  username: string;
  fullName: string;
  roles: Role[];
  /** Entreprise de l'utilisateur : viendra d'un claim du JWT (ex. "companyId"). */
  companyId: string | null;
}

const DEV_ROLE_KEY = 'fp.devRole';

/**
 * Point d'entrée unique pour l'identité de l'utilisateur.
 *
 * Mode 'dev' : utilisateur de démonstration, rôle choisi dans la barre du haut,
 * aucun jeton envoyé.
 *
 * Mode 'keycloak' (actuel) : user est rempli depuis keycloak.tokenParsed
 *   - username  ← preferred_username
 *   - fullName  ← name
 *   - roles     ← realm_access.roles (filtrés sur ADMIN / COLLABORATEUR)
 *   - companyId ← claim personnalisé "companyId"
 * et token() renvoie keycloak.token.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly mode = environment.auth.mode;

  private readonly _user = signal<AppUser>(
    this.mode === 'keycloak' ? this.keycloakUser() : this.devUser(this.storedDevRole()),
  );

  readonly user = this._user.asReadonly();
  readonly isAdmin = computed(() => this._user().roles.includes('ADMIN'));
  readonly roleLabel = computed(() => (this.isAdmin() ? 'ADMIN' : 'COLLABORATEUR'));
  readonly initials = computed(() =>
    this._user()
      .fullName.split(' ')
      .map((p) => p[0])
      .join('')
      .slice(0, 2)
      .toUpperCase(),
  );

  hasRole(role: Role): boolean {
    return this._user().roles.includes(role);
  }

  /** Jeton JWT à envoyer au Gateway (null en mode dev). */
  token(): string | null {
    return keycloak.token ?? null;
  }

  /** Mode dev uniquement : simuler l'autre rôle pour tester les droits. */
  switchDevRole(role: Role): void {
    if (this.mode !== 'dev') {
      return;
    }
    localStorage.setItem(DEV_ROLE_KEY, role);
    this._user.set(this.devUser(role));
  }

  logout(): void {
    if (this.mode === 'dev') {
      this.switchDevRole('ADMIN');
      return;
    }
    keycloak.logout({ redirectUri: window.location.origin });
  }

  /** Utilisateur connecté, lu dans le jeton Keycloak. */
  private keycloakUser(): AppUser {
    const claims = keycloak.tokenParsed;
    const username = claims?.['preferred_username'] ?? '';
    const roles = claims?.realm_access?.roles ?? [];
    return {
      username,
      fullName: claims?.['name'] ?? username,
      roles: roles.filter((r): r is Role => r === 'ADMIN' || r === 'COLLABORATEUR'),
      companyId: claims?.['companyId'] ?? null,
    };
  }

  private storedDevRole(): Role {
    return localStorage.getItem(DEV_ROLE_KEY) === 'COLLABORATEUR' ? 'COLLABORATEUR' : 'ADMIN';
  }

  private devUser(role: Role): AppUser {
    return {
      username: role === 'ADMIN' ? 'admin.demo' : 'collab.demo',
      fullName: role === 'ADMIN' ? 'Admin Démo' : 'Collaborateur Démo',
      roles: [role],
      companyId: null,
    };
  }
}
