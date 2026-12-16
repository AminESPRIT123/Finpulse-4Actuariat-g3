import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API } from '../../core/api';

/** Modèles alignés sur MS3 (tn.esprit.tresorerie). */
export type MovementType = 'INFLOW' | 'OUTFLOW';
export type MovementStatus = 'EXPECTED' | 'REALIZED';
export type SourceType = 'INVOICE' | 'MANUAL';

export interface CashMovement {
  id: string;
  companyId: string;
  type: MovementType;
  amount: number;
  date: string;
  status: MovementStatus;
  sourceType: SourceType;
  sourceId: string | null;
}

export interface CashMovementRequest {
  companyId: string;
  type: MovementType;
  amount: number;
  date: string;
  status: MovementStatus;
}

/** Appels REST vers MS3 (via le Gateway). */
@Injectable({ providedIn: 'root' })
export class TresorerieApi {
  private readonly http = inject(HttpClient);

  /** from et to doivent être fournis ensemble (règle MS3). */
  list(companyId: string, from?: string, to?: string): Observable<CashMovement[]> {
    let params = new HttpParams().set('companyId', companyId);
    if (from && to) {
      params = params.set('from', from).set('to', to);
    }
    return this.http.get<CashMovement[]>(API.treasury, { params });
  }

  create(body: CashMovementRequest): Observable<CashMovement> {
    return this.http.post<CashMovement>(API.treasury, body);
  }

  /** 409 si le mouvement vient d'une facture (géré par RabbitMQ). */
  update(id: string, body: CashMovementRequest): Observable<CashMovement> {
    return this.http.put<CashMovement>(`${API.treasury}/${id}`, body);
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${API.treasury}/${id}`);
  }
}

export interface ForecastPoint {
  date: string;
  balance: number;
}

/**
 * Calculs de trésorerie faits côté front à partir des mouvements de MS3.
 * (MS3 n'expose pas encore d'endpoint /forecast ; s'il arrive, remplacer ces fonctions.)
 */
export function signed(m: CashMovement): number {
  return m.type === 'INFLOW' ? Number(m.amount) : -Number(m.amount);
}

/** Solde réel aujourd'hui = solde initial + mouvements réalisés jusqu'à aujourd'hui. */
export function currentBalance(initial: number, movements: CashMovement[], today: string): number {
  return movements
    .filter((m) => m.status === 'REALIZED' && m.date <= today)
    .reduce((sum, m) => sum + signed(m), initial);
}

/** Solde prévu chaque jour de aujourd'hui à today + days (mouvements prévus inclus). */
export function forecast(start: number, movements: CashMovement[], today: string, days: number): ForecastPoint[] {
  const upcoming = movements.filter((m) => m.status === 'EXPECTED');
  // Les mouvements prévus en retard comptent aujourd'hui
  const byDay = new Map<string, number>();
  for (const m of upcoming) {
    const day = m.date < today ? today : m.date;
    byDay.set(day, (byDay.get(day) ?? 0) + signed(m));
  }
  const points: ForecastPoint[] = [];
  let balance = start;
  const d = new Date(today + 'T00:00:00');
  for (let i = 0; i <= days; i++) {
    const iso = isoDate(d);
    balance += byDay.get(iso) ?? 0;
    points.push({ date: iso, balance });
    d.setDate(d.getDate() + 1);
  }
  return points;
}

export function isoDate(d: Date): string {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}
