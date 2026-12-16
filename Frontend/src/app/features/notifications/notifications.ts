import { Component, computed, effect, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { CompanyContext } from '../../core/company-context.service';
import { httpErrorMessage } from '../../shared/http-error';
import { AppNotification, NotificationSeverity, NotificationsApi } from './notifications.api';

const SEVERITY_META: Record<NotificationSeverity, { label: string; chip: string }> = {
  HIGH: { label: 'Élevé', chip: 'fp-chip--danger' },
  MEDIUM: { label: 'Moyen', chip: 'fp-chip--warning' },
  LOW: { label: 'Info', chip: 'fp-chip--success' },
};

/** MS5 – Notifications (FastAPI + MongoDB). */
@Component({
  selector: 'fp-notifications',
  imports: [ReactiveFormsModule, DatePipe, RouterLink],
  templateUrl: './notifications.html',
  styleUrl: './notifications.scss',
})
export class Notifications {
  private readonly api = inject(NotificationsApi);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly auth = inject(AuthService);
  protected readonly context = inject(CompanyContext);

  protected readonly severityMeta = SEVERITY_META;

  protected readonly items = signal<AppNotification[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly toast = signal<string | null>(null);
  protected readonly filter = signal<'ALL' | 'UNREAD'>('ALL');

  protected readonly createOpen = signal(false);
  protected readonly createError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly createForm = this.fb.group({
    title: ['', Validators.required],
    message: ['', Validators.required],
    severity: this.fb.control<NotificationSeverity>('MEDIUM'),
  });

  protected readonly unread = computed(() => this.items().filter((n) => !n.read).length);

  protected readonly filtered = computed(() =>
    this.items()
      .filter((n) => this.filter() === 'ALL' || !n.read)
      .sort((a, b) => b.createdAt.localeCompare(a.createdAt)),
  );

  /** Regroupement par jour pour l'affichage. */
  protected readonly groups = computed(() => {
    const out: { day: string; items: AppNotification[] }[] = [];
    for (const n of this.filtered()) {
      const day = n.createdAt.slice(0, 10);
      const last = out[out.length - 1];
      if (last && last.day === day) {
        last.items.push(n);
      } else {
        out.push({ day, items: [n] });
      }
    }
    return out;
  });

  constructor() {
    effect(() => {
      const id = this.context.companyId();
      if (id) {
        this.load(id);
      } else {
        this.items.set([]);
      }
    });
  }

  protected reload(): void {
    const id = this.context.companyId();
    if (id) {
      this.load(id);
    }
  }

  private load(companyId: string): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.findAll(companyId).subscribe({
      next: (list) => {
        this.items.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(httpErrorMessage(err));
      },
    });
  }

  private replace(saved: AppNotification): void {
    this.items.update((list) => list.map((n) => (n.id === saved.id ? saved : n)));
    this.api.setCache(this.items());
  }

  protected toggleRead(n: AppNotification): void {
    this.actionError.set(null);
    this.api.update(n.id, { read: !n.read }).subscribe({
      next: (saved) => this.replace(saved),
      error: (err) => this.actionError.set(httpErrorMessage(err)),
    });
  }

  protected markAllRead(): void {
    const unread = this.items().filter((n) => !n.read);
    if (unread.length === 0) {
      return;
    }
    this.actionError.set(null);
    // MS5 n'a pas d'endpoint groupé : un PUT par notification
    forkJoin(unread.map((n) => this.api.update(n.id, { read: true }))).subscribe({
      next: (saved) => {
        saved.forEach((s) => this.replace(s));
        this.showToast(`${saved.length} notification(s) marquée(s) comme lue(s).`);
      },
      error: (err) => {
        this.actionError.set(httpErrorMessage(err));
        this.reload();
      },
    });
  }

  protected remove(n: AppNotification): void {
    if (!confirm(`Supprimer la notification « ${n.title} » ?`)) {
      return;
    }
    this.api.delete(n.id).subscribe({
      next: () => {
        this.items.update((list) => list.filter((x) => x.id !== n.id));
        this.api.setCache(this.items());
      },
      error: (err) => this.actionError.set(httpErrorMessage(err)),
    });
  }

  protected openCreate(): void {
    this.createError.set(null);
    this.createForm.reset({ title: '', message: '', severity: 'MEDIUM' });
    this.createOpen.set(true);
  }

  protected create(): void {
    const companyId = this.context.companyId();
    if (!companyId || this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }
    const v = this.createForm.getRawValue();
    this.saving.set(true);
    this.api.create({ companyId, title: v.title.trim(), message: v.message.trim(), severity: v.severity }).subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.items.update((list) => [saved, ...list]);
        this.api.setCache(this.items());
        this.createOpen.set(false);
        this.showToast('Notification de test envoyée.');
      },
      error: (err) => {
        this.saving.set(false);
        this.createError.set(httpErrorMessage(err));
      },
    });
  }

  private showToast(message: string): void {
    this.toast.set(message);
    setTimeout(() => this.toast.set(null), 3500);
  }
}
