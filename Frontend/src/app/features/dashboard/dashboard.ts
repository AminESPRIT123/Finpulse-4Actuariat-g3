import { Component, computed, effect, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { CompanyContext } from '../../core/company-context.service';
import { MoneyPipe } from '../../shared/money.pipe';
import { ForecastChart } from '../../shared/forecast-chart';
import { httpErrorMessage } from '../../shared/http-error';
import { EntrepriseApi } from '../entreprise/entreprise.api';
import { Invoice, STATUS_META } from '../facturation/invoice.model';
import { InvoiceService } from '../facturation/invoice.service';
import { AppNotification, NotificationsApi } from '../notifications/notifications.api';
import { RISK_TYPE_LABEL, RiskAlert, RisquesApi, SEVERITY_META } from '../risques/risques.api';
import { CashMovement, TresorerieApi, currentBalance, forecast, isoDate } from '../tresorerie/tresorerie.api';

/** État d'un bloc chargé depuis un microservice. */
interface Block<T> {
  loading: boolean;
  error: string | null;
  data: T;
}

function block<T>(data: T): Block<T> {
  return { loading: true, error: null, data };
}

/** Tableau de bord : synthèse MS1 → MS5 pour l'entreprise courante. */
@Component({
  selector: 'fp-dashboard',
  imports: [RouterLink, DatePipe, MoneyPipe, ForecastChart],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard {
  private readonly tresorerieApi = inject(TresorerieApi);
  private readonly invoiceService = inject(InvoiceService);
  private readonly risquesApi = inject(RisquesApi);
  private readonly notificationsApi = inject(NotificationsApi);
  private readonly entrepriseApi = inject(EntrepriseApi);
  protected readonly auth = inject(AuthService);
  protected readonly context = inject(CompanyContext);

  protected readonly today = isoDate(new Date());
  protected readonly typeLabel = RISK_TYPE_LABEL;
  protected readonly severityMeta = SEVERITY_META;
  protected readonly invoiceStatus = STATUS_META;

  protected readonly movements = signal(block<CashMovement[]>([]));
  protected readonly invoices = signal(block<Invoice[]>([]));
  protected readonly alerts = signal(block<RiskAlert[]>([]));
  protected readonly notifications = signal(block<AppNotification[]>([]));
  protected readonly threshold = signal<number | null>(null);

  // ---------- Trésorerie (MS3) ----------
  protected readonly balance = computed(() =>
    currentBalance(Number(this.context.company()?.initialBalance ?? 0), this.movements().data, this.today),
  );
  protected readonly series = computed(() => forecast(this.balance(), this.movements().data, this.today, 90));
  protected readonly horizons = computed(() =>
    [30, 60, 90].map((d) => ({ days: d, value: this.series()[d]?.balance ?? this.balance() })),
  );
  protected readonly tensionDay = computed(() => {
    const t = this.threshold();
    if (t === null) {
      return null;
    }
    const idx = this.series().findIndex((p) => p.balance < t);
    return idx < 0 ? null : idx;
  });

  // ---------- Factures (MS2) ----------
  protected readonly companyInvoices = computed(() =>
    this.invoices().data.filter((i) => i.companyId === this.context.companyId()),
  );
  protected readonly receivables = computed(() => this.sumRemaining('CUSTOMER'));
  protected readonly payables = computed(() => this.sumRemaining('SUPPLIER'));
  protected readonly overdue = computed(() =>
    this.companyInvoices()
      .filter((i) => i.status !== 'DRAFT' && Number(i.remainingAmount) > 0 && i.dueDate < this.today)
      .sort((a, b) => a.dueDate.localeCompare(b.dueDate)),
  );
  protected readonly upcoming = computed(() =>
    this.companyInvoices()
      .filter((i) => i.status !== 'DRAFT' && Number(i.remainingAmount) > 0 && i.dueDate >= this.today)
      .sort((a, b) => a.dueDate.localeCompare(b.dueDate))
      .slice(0, 5),
  );

  // ---------- Risques (MS4) ----------
  protected readonly activeAlerts = computed(() =>
    this.alerts()
      .data.filter((a) => a.status !== 'RESOLVED')
      .sort((a, b) => SEVERITY_META[a.severity].rank - SEVERITY_META[b.severity].rank),
  );
  protected readonly alertCounts = computed(() => ({
    HIGH: this.activeAlerts().filter((a) => a.severity === 'HIGH').length,
    MEDIUM: this.activeAlerts().filter((a) => a.severity === 'MEDIUM').length,
    LOW: this.activeAlerts().filter((a) => a.severity === 'LOW').length,
  }));

  // ---------- Notifications (MS5) ----------
  protected readonly latestNotifications = computed(() =>
    [...this.notifications().data].sort((a, b) => b.createdAt.localeCompare(a.createdAt)).slice(0, 4),
  );

  protected readonly greeting = computed(() => {
    const h = new Date().getHours();
    return h < 18 ? 'Bonjour' : 'Bonsoir';
  });

  constructor() {
    effect(() => {
      const id = this.context.companyId();
      if (id) {
        this.loadAll(id);
      }
    });
  }

  protected loadAll(companyId: string): void {
    this.fetch(this.movements, this.tresorerieApi.list(companyId));
    this.fetch(this.invoices, this.invoiceService.findAll());
    this.fetch(this.alerts, this.risquesApi.findByCompany(companyId));
    this.fetch(this.notifications, this.notificationsApi.findAll(companyId));
    this.entrepriseApi.getSettings(companyId).subscribe({
      next: (s) => this.threshold.set(Number(s.minCashThreshold)),
      error: () => this.threshold.set(null),
    });
  }

  protected refresh(): void {
    const id = this.context.companyId();
    if (id) {
      this.loadAll(id);
    }
  }

  private fetch<T>(target: ReturnType<typeof signal<Block<T>>>, source: Observable<T>): void {
    target.update((b) => ({ ...b, loading: true, error: null }));
    source.subscribe({
      next: (data) => target.set({ loading: false, error: null, data }),
      error: (err) => target.update((b) => ({ ...b, loading: false, error: httpErrorMessage(err) })),
    });
  }

  private sumRemaining(type: 'CUSTOMER' | 'SUPPLIER'): { total: number; count: number } {
    const list = this.companyInvoices().filter(
      (i) => i.type === type && i.status !== 'DRAFT' && Number(i.remainingAmount) > 0,
    );
    return { total: list.reduce((s, i) => s + Number(i.remainingAmount), 0), count: list.length };
  }

  protected daysLate(dueDate: string): number {
    return Math.round((Date.parse(this.today) - Date.parse(dueDate)) / 86400000);
  }
}
