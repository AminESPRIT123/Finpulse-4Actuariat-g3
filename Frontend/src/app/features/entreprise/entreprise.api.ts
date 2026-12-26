import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API } from '../../core/api';

/** Modèles alignés sur MS1 (tn.esprit.entreprise). */
export interface Company {
  id: string;
  name: string;
  taxId: string;
  initialBalance: number;
  currency: string;
  createdAt: string;
}

export interface CompanyRequest {
  name: string;
  taxId: string;
  initialBalance: number;
}

export interface CompanySettings {
  companyId: string;
  minCashThreshold: number;
  concentrationPercent: number;
  maxOutflowPerPeriod: number;
}

export type SettingsRequest = Omit<CompanySettings, 'companyId'>;

export type PartnerType = 'CLIENT' | 'SUPPLIER';

export interface Partner {
  id: string;
  companyId: string;
  name: string;
  type: PartnerType;
  status: 'ACTIVE' | 'INACTIVE';
}

export interface PartnerRequest {
  companyId: string;
  name: string;
  type: PartnerType;
}

/** Appels REST vers MS1 (via le Gateway). */
@Injectable({ providedIn: 'root' })
export class EntrepriseApi {
  private readonly http = inject(HttpClient);

  findCompanies(): Observable<Company[]> {
    return this.http.get<Company[]>(API.companies);
  }

  findCompany(id: string): Observable<Company> {
    return this.http.get<Company>(`${API.companies}/${id}`);
  }

  createCompany(body: CompanyRequest): Observable<Company> {
    return this.http.post<Company>(API.companies, body);
  }

  updateCompany(id: string, body: CompanyRequest): Observable<Company> {
    return this.http.put<Company>(`${API.companies}/${id}`, body);
  }

  deleteCompany(id: string): Observable<void> {
    return this.http.delete<void>(`${API.companies}/${id}`);
  }

  /** 404 « Paramètres non configurés » tant que l'ADMIN ne les a pas enregistrés. */
  getSettings(companyId: string): Observable<CompanySettings> {
    return this.http.get<CompanySettings>(`${API.companies}/${companyId}/settings`);
  }

  saveSettings(companyId: string, body: SettingsRequest): Observable<CompanySettings> {
    return this.http.put<CompanySettings>(`${API.companies}/${companyId}/settings`, body);
  }

  createPartner(body: PartnerRequest): Observable<Partner> {
    return this.http.post<Partner>(API.partners, body);
  }

  findPartner(id: string): Observable<Partner> {
    return this.http.get<Partner>(`${API.partners}/${id}`);
  }
}
