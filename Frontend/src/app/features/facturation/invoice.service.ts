import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Invoice, InvoiceRequest, PaymentRequest } from './invoice.model';

/** Appels REST vers MS2, via le Gateway (route /api/invoices/**). */
@Injectable({ providedIn: 'root' })
export class InvoiceService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/invoices';

  findAll(): Observable<Invoice[]> {
    return this.http.get<Invoice[]>(this.baseUrl);
  }

  findById(id: string): Observable<Invoice> {
    return this.http.get<Invoice>(`${this.baseUrl}/${id}`);
  }

  create(request: InvoiceRequest): Observable<Invoice> {
    return this.http.post<Invoice>(this.baseUrl, request);
  }

  /** Autorisé seulement pour un brouillon (sinon 409). */
  update(id: string, request: InvoiceRequest): Observable<Invoice> {
    return this.http.put<Invoice>(`${this.baseUrl}/${id}`, request);
  }

  /** Émission : DRAFT → PENDING (409 si déjà émise). */
  issue(id: string): Observable<Invoice> {
    return this.http.post<Invoice>(`${this.baseUrl}/${id}/issue`, {});
  }

  /** Règlement : MS2 met à jour le statut et publie PaymentRecorded vers MS3. */
  recordPayment(id: string, request: PaymentRequest): Observable<Invoice> {
    return this.http.post<Invoice>(`${this.baseUrl}/${id}/payments`, request);
  }

  /** Autorisé seulement pour un brouillon (sinon 409). */
  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
