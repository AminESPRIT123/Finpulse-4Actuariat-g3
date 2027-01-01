import { Component, computed, effect, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CompanyContext } from '../../core/company-context.service';
import { MoneyPipe } from '../../shared/money.pipe';
import { ForecastChart } from '../../shared/forecast-chart';
import { httpErrorMessage } from '../../shared/http-error';
import { EntrepriseApi } from '../entreprise/entreprise.api';
import {
  CashMovement,
  MovementStatus,
  MovementType,
  TresorerieApi,
  currentBalance,
  forecast,
  isoDate,
  signed,
} from './tresorerie.api';

type Horizon = 30 | 60 | 90;

/** MS3 – Trésorerie : solde, prévisions 30/60/90 j, mouvements réels et prévus. */
@Component({
  selector: 'fp-tresorerie',
  imports: [ReactiveFormsModule, DatePipe, MoneyPipe, ForecastChart],
  templateUrl: './tresorerie.html',
  styleUrl: './tresorerie.scss',
})
export class Tresorerie {
  private readonly api = inject(TresorerieApi);
  private readonly entrepriseApi = inject(EntrepriseApi);
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly context = inject(CompanyContext);

  protected readonly today = isoDate(new Date());

  protected readonly movements = signal<CashMovement[]>([]);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly threshold = signal<number | null>(null);
  protected readonly toast = signal<string | null>(null);

  protected readonly horizon = signal<Horizon>(90);
  protected readonly statusFilter = signal<MovementStatus | 'ALL'>('ALL');
  protected readonly typeFilter = signal<MovementType | 'ALL'>('ALL');
  protected readonly from = signal('');
  protected readonly to = signal('');

  /** null = fermé, 'new' = création, CashMovement = modification */
  protected readonly formTarget = signal<CashMovement | 'new' | null>(null);
  protected readonly formError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly form = this.fb.group({
    type: this.fb.control<MovementType>('INFLOW'),
    status: this.fb.control<MovementStatus>('EXPECTED'),
    amount: [0, [Validators.required, Validators.min(0.001)]],
    date: [this.today, Validators.required],
  });

  // ---------- Calculs ----------
  protected readonly balance = computed(() =>
    currentBalance(Number(this.context.company()?.initialBalance ?? 0), this.movements(), this.today),
  );

  protected readonly series = computed(() => forecast(this.balance(), this.movements(), this.today, 90));

  protected readonly horizons = computed(() =>
    ([30, 60, 90] as Horizon[]).map((days) => {
      const pts = this.series().slice(0, days + 1);
      const end = pts[pts.length - 1]?.balance ?? this.balance();
      const lowest = Math.min(...pts.map((p) => p.balance));
      const t = this.threshold();
      return {
        days,
        end,
        delta: end - this.balance(),
        absDelta: Math.abs(end - this.balance()),
        lowest,
        tension: t !== null && lowest < t,
      };
    }),
  );

  protected readonly chartPoints = computed(() => this.series().slice(0, this.horizon() + 1));

  protected readonly overdueExpected = computed(
    () => this.movements().filter((m) => m.status === 'EXPECTED' && m.date < this.today).length,
  );

  protected readonly filtered = computed(() => {
    const status = this.statusFilter();
    const type = this.typeFilter();
    const from = this.from();
    const to = this.to();
    return this.movements()
      .filter((m) => status === 'ALL' || m.status === status)
      .filter((m) => type === 'ALL' || m.type === type)
      .filter((m) => !from || m.date >= from)
      .filter((m) => !to || m.date <= to)
      .sort((a, b) => b.date.localeCompare(a.date));
  });

  protected readonly filteredNet = computed(() => this.filtered().reduce((s, m) => s + signed(m), 0));

  constructor() {
    effect(() => {
      const id = this.context.companyId();
      if (id) {
        this.load(id);
        this.loadThreshold(id);
      } else {
        this.movements.set([]);
      }
    });
  }

  protected reload(): void {
    const id = this.context.companyId();
    if (id) {
      this.load(id);
      this.loadThreshold(id);
    }
  }

  private load(companyId: string): void {
    this.loading.set(true);
    this.error.set(null);
    // Tous les mouvements : les filtres de dates sont appliqués localement
    this.api.list(companyId).subscribe({
      next: (list) => {
        this.movements.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(httpErrorMessage(err));
      },
    });
  }

  private loadThreshold(companyId: string): void {
    this.entrepriseApi.getSettings(companyId).subscribe({
      next: (s) => this.threshold.set(Number(s.minCashThreshold)),
      error: () => this.threshold.set(null),
    });
  }

  protected resetFilters(): void {
    this.statusFilter.set('ALL');
    this.typeFilter.set('ALL');
    this.from.set('');
    this.to.set('');
  }

  // ---------- Formulaire ----------
  protected openForm(target: CashMovement | 'new'): void {
    this.formError.set(null);
    if (target === 'new') {
      this.form.reset({ type: 'INFLOW', status: 'EXPECTED', amount: 0, date: this.today });
    } else {
      this.form.reset({
        type: target.type,
        status: target.status,
        amount: Number(target.amount),
        date: target.date,
      });
    }
    this.formTarget.set(target);
  }

  protected save(): void {
    const companyId = this.context.companyId();
    this.formError.set(null);
    if (!companyId || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { date, status } = this.form.getRawValue();
    if (status === 'REALIZED' && date > this.today) {
      this.formError.set('Un mouvement réalisé ne peut pas avoir une date future.');
      return;
    }
    if (status === 'EXPECTED' && date < this.today) {
      this.formError.set('Un mouvement prévu ne peut pas avoir une date passée.');
      return;
    }
    const target = this.formTarget();
    const body = { companyId, ...this.form.getRawValue(), amount: Number(this.form.getRawValue().amount) };
    const call = target && target !== 'new' ? this.api.update(target.id, body) : this.api.create(body);

    this.saving.set(true);
    call.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.movements.update((list) =>
          list.some((m) => m.id === saved.id) ? list.map((m) => (m.id === saved.id ? saved : m)) : [...list, saved],
        );
        this.formTarget.set(null);
        this.showToast(target === 'new' ? 'Mouvement ajouté.' : 'Mouvement modifié.');
      },
      error: (err) => {
        this.saving.set(false);
        this.formError.set(httpErrorMessage(err));
      },
    });
  }

  /** Un mouvement prévu devient réalisé (même date, même montant). */
  protected markRealized(m: CashMovement): void {
    const companyId = this.context.companyId();
    if (!companyId) {
      return;
    }
    this.api
      .update(m.id, { companyId, type: m.type, amount: Number(m.amount), date: m.date, status: 'REALIZED' })
      .subscribe({
        next: (saved) => {
          this.movements.update((list) => list.map((x) => (x.id === saved.id ? saved : x)));
          this.showToast('Mouvement marqué comme réalisé.');
        },
        error: (err) => this.showToast(httpErrorMessage(err)),
      });
  }

  protected remove(m: CashMovement): void {
    if (!confirm('Supprimer ce mouvement manuel ?')) {
      return;
    }
    this.api.delete(m.id).subscribe({
      next: () => {
        this.movements.update((list) => list.filter((x) => x.id !== m.id));
        this.showToast('Mouvement supprimé.');
      },
      error: (err) => this.showToast(httpErrorMessage(err)),
    });
  }

  protected signed(m: CashMovement): number {
    return signed(m);
  }

  private showToast(message: string): void {
    this.toast.set(message);
    setTimeout(() => this.toast.set(null), 3500);
  }
}
