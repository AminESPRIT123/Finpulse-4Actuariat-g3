import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API } from '../../core/api';

/** Modèles alignés sur MS4 (tn.esprit.risques). */
export type RiskType = 'LATE_PAYMENT' | 'CASH_TENSION' | 'CLIENT_CONCENTRATION' | 'HIGH_OUTFLOWS';
export type RiskSeverity = 'LOW' | 'MEDIUM' | 'HIGH';
export type RiskStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED';

export interface RiskAlert {
  id: number;
  companyId: string;
  factureId: string | null;
  type: RiskType;
  severity: RiskSeverity;
  status: RiskStatus;
  detectedAt: string;
  message: string;
  factors: Record<string, unknown> | null;
  resolutionComment: string | null;
  resolvedBy: string | null;
  resolvedAt: string | null;
}

export interface RiskAlertRequest {
  companyId: string;
  factureId: string | null;
  type: RiskType;
  severity: RiskSeverity;
  status: RiskStatus;
  message: string;
  factors: Record<string, unknown> | null;
  resolutionComment: string | null;
  resolvedBy: string | null;
}

/** GET /{id}/details : alerte enrichie par OpenFeign (MS1 + MS2). */
export interface RiskDetails {
  id: number;
  type: RiskType;
  severity: RiskSeverity;
  status: RiskStatus;
  message: string;
  entreprise: { id: string; name: string; taxId: string; initialBalance: number; currency: string } | null;
  facture: {
    id: string;
    reference: string;
    partnerName: string;
    type: string;
    issueDate: string;
    dueDate: string;
    totalAmount: number;
    paidAmount: number;
    remainingAmount: number;
    status: string;
  } | null;
}

export const RISK_TYPE_LABEL: Record<RiskType, string> = {
  LATE_PAYMENT: 'Retard de paiement',
  CASH_TENSION: 'Tension de trésorerie',
  CLIENT_CONCENTRATION: 'Concentration client',
  HIGH_OUTFLOWS: 'Sorties élevées',
};

export const SEVERITY_META: Record<RiskSeverity, { label: string; chip: string; rank: number }> = {
  HIGH: { label: 'Élevé', chip: 'fp-chip--danger', rank: 0 },
  MEDIUM: { label: 'Moyen', chip: 'fp-chip--warning', rank: 1 },
  LOW: { label: 'Faible', chip: 'fp-chip--success', rank: 2 },
};

export const RISK_STATUS_META: Record<RiskStatus, { label: string; chip: string }> = {
  OPEN: { label: 'Ouverte', chip: 'fp-chip--pink' },
  IN_PROGRESS: { label: 'En cours', chip: 'fp-chip--violet' },
  RESOLVED: { label: 'Résolue', chip: 'fp-chip--neutral' },
};

/** Appels REST vers MS4 (via le Gateway). */
@Injectable({ providedIn: 'root' })
export class RisquesApi {
  private readonly http = inject(HttpClient);

  findByCompany(companyId: string): Observable<RiskAlert[]> {
    return this.http.get<RiskAlert[]>(API.riskAlerts, { params: new HttpParams().set('companyId', companyId) });
  }

  details(id: number): Observable<RiskDetails> {
    return this.http.get<RiskDetails>(`${API.riskAlerts}/${id}/details`);
  }

  create(body: RiskAlertRequest): Observable<RiskAlert> {
    return this.http.post<RiskAlert>(API.riskAlerts, body);
  }

  update(id: number, body: RiskAlertRequest): Observable<RiskAlert> {
    return this.http.put<RiskAlert>(`${API.riskAlerts}/${id}`, body);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${API.riskAlerts}/${id}`);
  }
}

/** Requête PUT complète à partir d'une alerte existante (MS4 attend tous les champs). */
export function toRequest(a: RiskAlert, changes: Partial<RiskAlertRequest> = {}): RiskAlertRequest {
  return {
    companyId: a.companyId,
    factureId: a.factureId,
    type: a.type,
    severity: a.severity,
    status: a.status,
    message: a.message,
    factors: a.factors,
    resolutionComment: a.resolutionComment,
    resolvedBy: a.resolvedBy,
    ...changes,
  };
}
