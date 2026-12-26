import { Injectable, computed, inject, signal } from '@angular/core';
import { AuthService } from './auth/auth.service';
import { Company, EntrepriseApi } from '../features/entreprise/entreprise.api';
import { httpErrorMessage } from '../shared/http-error';

const SELECTED_KEY = 'fp.companyId';

/**
 * Entreprise sur laquelle travaille l'utilisateur, partagée par tous les écrans.
 * Avec Keycloak, elle viendra du claim companyId du JWT (sélecteur masqué).
 * En mode dev, elle se choisit dans la barre du haut.
 */
@Injectable({ providedIn: 'root' })
export class CompanyContext {
  private readonly api = inject(EntrepriseApi);
  private readonly auth = inject(AuthService);

  readonly companies = signal<Company[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  private readonly selectedId = signal<string | null>(localStorage.getItem(SELECTED_KEY));

  /** Identifiant de l'entreprise courante (null tant qu'aucune n'est connue). */
  readonly companyId = computed(() => this.auth.user().companyId ?? this.selectedId());
  readonly company = computed(() => this.companies().find((c) => c.id === this.companyId()) ?? null);
  /** Le sélecteur n'a de sens que si le JWT ne fixe pas l'entreprise. */
  readonly canSwitch = computed(() => !this.auth.user().companyId);

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.findCompanies().subscribe({
      next: (list) => {
        this.companies.set(list);
        this.loading.set(false);
        const current = this.selectedId();
        if (!current || !list.some((c) => c.id === current)) {
          this.select(list[0]?.id ?? null);
        }
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(httpErrorMessage(err));
      },
    });
  }

  select(id: string | null): void {
    this.selectedId.set(id);
    if (id) {
      localStorage.setItem(SELECTED_KEY, id);
    } else {
      localStorage.removeItem(SELECTED_KEY);
    }
  }

  /** Après création / modification / suppression dans MS1. */
  upsert(company: Company): void {
    this.companies.update((list) =>
      list.some((c) => c.id === company.id)
        ? list.map((c) => (c.id === company.id ? company : c))
        : [...list, company],
    );
  }

  remove(id: string): void {
    this.companies.update((list) => list.filter((c) => c.id !== id));
    if (this.selectedId() === id) {
      this.select(this.companies()[0]?.id ?? null);
    }
  }
}
