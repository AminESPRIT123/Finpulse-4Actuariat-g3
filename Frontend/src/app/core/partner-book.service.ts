import { Injectable, signal } from '@angular/core';
import { Partner } from '../features/entreprise/entreprise.api';

const KEY = 'fp.partners';

/**
 * Carnet local des partenaires créés depuis l'écran MS1.
 * MS1 n'expose pas encore GET /api/partners?companyId=… : ce carnet permet
 * de retrouver leurs identifiants (pour MS2) en attendant cet endpoint.
 */
@Injectable({ providedIn: 'root' })
export class PartnerBook {
  private readonly all = signal<Partner[]>(this.read());

  forCompany(companyId: string | null): Partner[] {
    return companyId ? this.all().filter((p) => p.companyId === companyId) : [];
  }

  add(partner: Partner): void {
    this.all.update((list) => [...list.filter((p) => p.id !== partner.id), partner]);
    localStorage.setItem(KEY, JSON.stringify(this.all()));
  }

  remove(id: string): void {
    this.all.update((list) => list.filter((p) => p.id !== id));
    localStorage.setItem(KEY, JSON.stringify(this.all()));
  }

  private read(): Partner[] {
    try {
      return JSON.parse(localStorage.getItem(KEY) ?? '[]') as Partner[];
    } catch {
      return [];
    }
  }
}
