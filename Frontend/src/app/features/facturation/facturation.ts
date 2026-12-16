import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MoneyPipe } from '../../shared/money.pipe';
import { CompanyContext } from '../../core/company-context.service';
import { httpErrorMessage } from '../../shared/http-error';
import { InvoiceService } from './invoice.service';
import {
  Invoice,
  InvoiceStatus,
  InvoiceType,
  METHOD_LABEL,
  STATUS_META,
  STATUS_ORDER,
  TYPE_LABEL,
} from './invoice.model';
import { InvoiceForm, KnownPartner } from './invoice-form/invoice-form';
import { PaymentForm } from './payment-form/payment-form';

type TypeFilter = 'ALL' | InvoiceType;

@Component({
  selector: 'fp-facturation',
  imports: [DatePipe, MoneyPipe, InvoiceForm, PaymentForm],
  templateUrl: './facturation.html',
  styleUrl: './facturation.scss',
})
export class Facturation implements OnInit {
  private readonly invoiceService = inject(InvoiceService);
  protected readonly context = inject(CompanyContext);

  protected readonly statusMeta = STATUS_META;
  protected readonly statusOrder = STATUS_ORDER;
  protected readonly typeLabel = TYPE_LABEL;

  // --- État ---
  protected readonly invoices = signal<Invoice[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly toast = signal<string | null>(null);
  protected readonly busy = signal(false);
  protected readonly paymentFormOpen = signal(false);
  protected readonly methodLabel = METHOD_LABEL;

  protected readonly search = signal('');
  protected readonly statusFilter = signal<InvoiceStatus | 'ALL'>('ALL');
  protected readonly typeFilter = signal<TypeFilter>('ALL');
  protected readonly selectedId = signal<string | null>(null);

  /** null = fermé, 'new' = création, Invoice = modification d'un brouillon */
  protected readonly formTarget = signal<Invoice | 'new' | null>(null);

  // --- Dérivés ---
  /** Factures de l'entreprise courante (MS2 renvoie toutes les entreprises). */
  protected readonly companyInvoices = computed(() => {
    const companyId = this.context.companyId();
    return this.invoices().filter((i) => i.companyId === companyId);
  });

  protected readonly counters = computed(() =>
    this.statusOrder.map((status) => {
      const list = this.companyInvoices().filter((i) => i.status === status);
      const amount = list.reduce(
        (sum, i) => sum + Number(status === 'PAID' ? i.totalAmount : i.remainingAmount),
        0,
      );
      return { status, count: list.length, amount };
    }),
  );

  protected readonly filtered = computed(() => {
    const q = this.search().trim().toLowerCase();
    const status = this.statusFilter();
    const type = this.typeFilter();
    return this.companyInvoices()
      .filter((i) => status === 'ALL' || i.status === status)
      .filter((i) => type === 'ALL' || i.type === type)
      .filter(
        (i) =>
          !q ||
          i.reference.toLowerCase().includes(q) ||
          (i.partnerName ?? '').toLowerCase().includes(q),
      )
      .sort((a, b) => b.issueDate.localeCompare(a.issueDate));
  });

  protected readonly statusFilterLabel = computed(() => {
    const status = this.statusFilter();
    return status === 'ALL' ? null : STATUS_META[status].label;
  });

  protected readonly selected = computed(
    () => this.invoices().find((i) => i.id === this.selectedId()) ?? null,
  );

  /** Partenaires déjà facturés : proposés dans le formulaire (MS1 n'expose pas encore de liste). */
  protected readonly knownPartners = computed<KnownPartner[]>(() => {
    const map = new Map<string, KnownPartner>();
    for (const i of this.companyInvoices()) {
      map.set(i.partnerId, { id: i.partnerId, name: i.partnerName, companyId: i.companyId });
    }
    return [...map.values()].sort((a, b) => a.name.localeCompare(b.name));
  });

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.invoiceService.findAll().subscribe({
      next: (list) => {
        this.invoices.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(httpErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected toggleStatus(status: InvoiceStatus): void {
    this.statusFilter.update((current) => (current === status ? 'ALL' : status));
  }

  protected select(invoice: Invoice): void {
    this.actionError.set(null);
    this.paymentFormOpen.set(false);
    this.selectedId.set(this.selectedId() === invoice.id ? null : invoice.id);
  }

  protected paidPercent(invoice: Invoice): number {
    const total = Number(invoice.totalAmount);
    return total > 0 ? Math.round((Number(invoice.paidAmount) / total) * 100) : 0;
  }

  protected openCreate(): void {
    this.formTarget.set('new');
  }

  protected openEdit(invoice: Invoice): void {
    this.formTarget.set(invoice);
  }

  protected onSaved(invoice: Invoice): void {
    const exists = this.invoices().some((i) => i.id === invoice.id);
    this.invoices.update((list) =>
      exists ? list.map((i) => (i.id === invoice.id ? invoice : i)) : [invoice, ...list],
    );
    this.selectedId.set(invoice.id);
    this.formTarget.set(null);
    this.showToast(exists ? 'Brouillon mis à jour.' : `Facture ${invoice.reference} créée.`);
  }

  protected remove(invoice: Invoice): void {
    if (!confirm(`Supprimer le brouillon ${invoice.reference} ?`)) {
      return;
    }
    this.actionError.set(null);
    this.invoiceService.delete(invoice.id).subscribe({
      next: () => {
        this.invoices.update((list) => list.filter((i) => i.id !== invoice.id));
        this.selectedId.set(null);
        this.showToast(`Brouillon ${invoice.reference} supprimé.`);
      },
      error: (err) => this.actionError.set(httpErrorMessage(err)),
    });
  }

  protected issue(invoice: Invoice): void {
    if (!confirm(`Émettre ${invoice.reference} ? Elle ne sera plus modifiable.`)) {
      return;
    }
    this.actionError.set(null);
    this.busy.set(true);
    this.invoiceService.issue(invoice.id).subscribe({
      next: (updated) => {
        this.busy.set(false);
        this.replace(updated);
        this.showToast(`Facture ${updated.reference} émise.`);
      },
      error: (err) => {
        this.busy.set(false);
        this.actionError.set(httpErrorMessage(err));
      },
    });
  }

  protected openPayment(): void {
    this.actionError.set(null);
    this.paymentFormOpen.set(true);
  }

  protected onPaymentSaved(updated: Invoice): void {
    this.replace(updated);
    this.paymentFormOpen.set(false);
    this.showToast(
      updated.status === 'PAID'
        ? `Facture ${updated.reference} soldée.`
        : `Règlement enregistré sur ${updated.reference}.`,
    );
  }

  private replace(updated: Invoice): void {
    this.invoices.update((list) => list.map((i) => (i.id === updated.id ? updated : i)));
  }

  private showToast(message: string): void {
    this.toast.set(message);
    setTimeout(() => this.toast.set(null), 3500);
  }
}
