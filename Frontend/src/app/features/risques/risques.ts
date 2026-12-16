import { Component, computed, effect, inject, signal } from '@angular/core';
import { DatePipe, KeyValuePipe } from '@angular/common';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import { CompanyContext } from '../../core/company-context.service';
import { MoneyPipe } from '../../shared/money.pipe';
import { httpErrorMessage } from '../../shared/http-error';
import { Invoice } from '../facturation/invoice.model';
import { InvoiceService } from '../facturation/invoice.service';
import {
  RISK_STATUS_META,
  RISK_TYPE_LABEL,
  RiskAlert,
  RiskDetails,
  RiskSeverity,
  RiskStatus,
  RiskType,
  RisquesApi,
  SEVERITY_META,
  toRequest,
} from './risques.api';

/** MS4 – Risques : alertes détectées, prise en charge et résolution. */
@Component({
  selector: 'fp-risques',
  imports: [ReactiveFormsModule, DatePipe, KeyValuePipe, MoneyPipe],
  templateUrl: './risques.html',
  styleUrl: './risques.scss',
})
export class Risques {
  private readonly api = inject(RisquesApi);
  private readonly invoiceService = inject(InvoiceService);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly auth = inject(AuthService);
  protected readonly context = inject(CompanyContext);

  protected readonly typeLabel = RISK_TYPE_LABEL;
  protected readonly severityMeta = SEVERITY_META;
  protected readonly statusMeta = RISK_STATUS_META;
  protected readonly types = Object.keys(RISK_TYPE_LABEL) as RiskType[];

  protected readonly alerts = signal<RiskAlert[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly toast = signal<string | null>(null);
  protected readonly busy = signal(false);

  protected readonly statusFilter = signal<RiskStatus | 'ACTIVE' | 'ALL'>('ACTIVE');
  protected readonly severityFilter = signal<RiskSeverity | 'ALL'>('ALL');

  protected readonly selectedId = signal<number | null>(null);
  protected readonly details = signal<RiskDetails | null>(null);
  protected readonly detailsError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly resolving = signal(false);
  protected readonly resolutionComment = signal('');

  // Création manuelle (test de MS4)
  protected readonly createOpen = signal(false);
  protected readonly createError = signal<string | null>(null);
  protected readonly invoices = signal<Invoice[]>([]);
  protected readonly createForm = this.fb.group({
    type: this.fb.control<RiskType>('LATE_PAYMENT'),
    severity: this.fb.control<RiskSeverity>('MEDIUM'),
    factureId: [''],
    message: ['', [Validators.required, Validators.maxLength(1000)]],
  });

  // ---------- Dérivés ----------
  protected readonly counters = computed(() => {
    const active = this.alerts().filter((a) => a.status !== 'RESOLVED');
    return {
      active: active.length,
      high: active.filter((a) => a.severity === 'HIGH').length,
      medium: active.filter((a) => a.severity === 'MEDIUM').length,
      low: active.filter((a) => a.severity === 'LOW').length,
      inProgress: active.filter((a) => a.status === 'IN_PROGRESS').length,
      resolved: this.alerts().length - active.length,
    };
  });

  protected readonly filtered = computed(() => {
    const status = this.statusFilter();
    const severity = this.severityFilter();
    return this.alerts()
      .filter((a) =>
        status === 'ALL' ? true : status === 'ACTIVE' ? a.status !== 'RESOLVED' : a.status === status,
      )
      .filter((a) => severity === 'ALL' || a.severity === severity)
      .sort(
        (a, b) =>
          SEVERITY_META[a.severity].rank - SEVERITY_META[b.severity].rank ||
          b.detectedAt.localeCompare(a.detectedAt),
      );
  });

  protected readonly severityChip = computed(() => {
    const s = this.severityFilter();
    return s === 'ALL' ? null : SEVERITY_META[s];
  });

  protected readonly selected = computed(() => this.alerts().find((a) => a.id === this.selectedId()) ?? null);

  /** Factures non soldées de l'entreprise (MS4 refuse une facture soldée). */
  protected readonly openInvoices = computed(() =>
    this.invoices().filter((i) => i.companyId === this.context.companyId() && Number(i.remainingAmount) > 0),
  );

  constructor() {
    effect(() => {
      const id = this.context.companyId();
      this.selectedId.set(null);
      if (id) {
        this.load(id);
      } else {
        this.alerts.set([]);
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
    this.api.findByCompany(companyId).subscribe({
      next: (list) => {
        this.alerts.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(httpErrorMessage(err));
      },
    });
  }

  protected select(alert: RiskAlert): void {
    if (this.selectedId() === alert.id) {
      this.selectedId.set(null);
      return;
    }
    this.selectedId.set(alert.id);
    this.details.set(null);
    this.detailsError.set(null);
    this.actionError.set(null);
    this.resolving.set(false);
    this.resolutionComment.set('');
    // Détails enrichis par OpenFeign (MS1 + MS2)
    this.api.details(alert.id).subscribe({
      next: (d) => this.details.set(d),
      error: (err) => this.detailsError.set(httpErrorMessage(err)),
    });
  }

  // ---------- Actions ----------
  protected takeOver(alert: RiskAlert): void {
    this.updateAlert(alert, { status: 'IN_PROGRESS' }, 'Alerte prise en charge.');
  }

  protected reopen(alert: RiskAlert): void {
    this.updateAlert(alert, { status: 'OPEN', resolutionComment: null, resolvedBy: null }, 'Alerte rouverte.');
  }

  protected confirmResolve(alert: RiskAlert): void {
    const comment = this.resolutionComment().trim();
    if (!comment) {
      this.actionError.set('Indiquez comment le risque a été traité.');
      return;
    }
    this.updateAlert(
      alert,
      { status: 'RESOLVED', resolutionComment: comment, resolvedBy: this.auth.user().username },
      'Alerte résolue.',
    );
  }

  private updateAlert(alert: RiskAlert, changes: Parameters<typeof toRequest>[1], message: string): void {
    this.busy.set(true);
    this.actionError.set(null);
    this.api.update(alert.id, toRequest(alert, changes)).subscribe({
      next: (saved) => {
        this.busy.set(false);
        this.resolving.set(false);
        this.alerts.update((list) => list.map((a) => (a.id === saved.id ? saved : a)));
        this.showToast(message);
      },
      error: (err) => {
        this.busy.set(false);
        this.actionError.set(httpErrorMessage(err));
      },
    });
  }

  protected remove(alert: RiskAlert): void {
    if (!confirm(`Supprimer l'alerte #${alert.id} ?`)) {
      return;
    }
    this.api.delete(alert.id).subscribe({
      next: () => {
        this.alerts.update((list) => list.filter((a) => a.id !== alert.id));
        this.selectedId.set(null);
        this.showToast('Alerte supprimée.');
      },
      error: (err) => this.actionError.set(httpErrorMessage(err)),
    });
  }

  // ---------- Création ----------
  protected openCreate(): void {
    this.createError.set(null);
    this.createForm.reset({ type: 'LATE_PAYMENT', severity: 'MEDIUM', factureId: '', message: '' });
    this.createOpen.set(true);
    this.invoiceService.findAll().subscribe({
      next: (list) => this.invoices.set(list),
      error: () => this.invoices.set([]),
    });
  }

  protected create(): void {
    const companyId = this.context.companyId();
    if (!companyId || this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }
    const v = this.createForm.getRawValue();
    this.busy.set(true);
    this.createError.set(null);
    this.api
      .create({
        companyId,
        factureId: v.factureId || null,
        type: v.type,
        severity: v.severity,
        status: 'OPEN',
        message: v.message.trim(),
        factors: { source: 'saisie manuelle', createdBy: this.auth.user().username },
        resolutionComment: null,
        resolvedBy: null,
      })
      .subscribe({
        next: (saved) => {
          this.busy.set(false);
          this.alerts.update((list) => [saved, ...list]);
          this.createOpen.set(false);
          this.showToast(`Alerte #${saved.id} créée.`);
        },
        error: (err) => {
          this.busy.set(false);
          this.createError.set(httpErrorMessage(err));
        },
      });
  }

  protected formatFactor(value: unknown): string {
    if (value === null || value === undefined) {
      return '—';
    }
    return typeof value === 'object' ? JSON.stringify(value) : String(value);
  }

  private showToast(message: string): void {
    this.toast.set(message);
    setTimeout(() => this.toast.set(null), 3500);
  }
}
