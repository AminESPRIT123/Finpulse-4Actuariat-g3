import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API } from '../../core/api';

/** Modèles alignés sur MS5 (FastAPI, schemas/notification.py). */
export type NotificationSeverity = 'LOW' | 'MEDIUM' | 'HIGH';

export interface AppNotification {
  id: string;
  companyId: string;
  alertId: string | null;
  title: string;
  message: string;
  severity: NotificationSeverity;
  read: boolean;
  createdAt: string;
  readAt: string | null;
}

export interface NotificationCreate {
  companyId: string;
  alertId?: string | null;
  title: string;
  message: string;
  severity: NotificationSeverity;
}

export interface NotificationUpdate {
  title?: string;
  message?: string;
  severity?: NotificationSeverity;
  read?: boolean;
}

/** Appels REST vers MS5 + compteur de non lues partagé (cloche de la barre du haut). */
@Injectable({ providedIn: 'root' })
export class NotificationsApi {
  private readonly http = inject(HttpClient);

  private readonly cache = signal<AppNotification[]>([]);
  readonly unreadCount = computed(() => this.cache().filter((n) => !n.read).length);

  findAll(companyId: string): Observable<AppNotification[]> {
    const params = new HttpParams().set('companyId', companyId);
    return this.http
      .get<AppNotification[]>(API.notifications, { params })
      .pipe(tap((list) => this.cache.set(list)));
  }

  create(body: NotificationCreate): Observable<AppNotification> {
    return this.http.post<AppNotification>(API.notifications, body);
  }

  update(id: string, body: NotificationUpdate): Observable<AppNotification> {
    return this.http.put<AppNotification>(`${API.notifications}${id}`, body);
  }

  delete(id: string): Observable<unknown> {
    return this.http.delete(`${API.notifications}${id}`);
  }

  /** Mise à jour locale du compteur après une action sur la page. */
  setCache(list: AppNotification[]): void {
    this.cache.set(list);
  }
}
