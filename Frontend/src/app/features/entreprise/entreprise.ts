import { Component, computed, effect, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import { CompanyContext } from '../../core/company-context.service';
import { PartnerBook } from '../../core/partner-book.service';
import { MoneyPipe } from '../../shared/money.pipe';
import { httpErrorMessage } from '../../shared/http-error';
import { Company, CompanySettings, EntrepriseApi, Partner, PartnerType } from './entreprise.api';

const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** MS1 – Entreprise & tiers : fiche, paramètres financiers, partenaires. */
@Component({
  selector: 'fp-entreprise',
  imports: [ReactiveFormsModule, DatePipe, MoneyPipe],
  templateUrl: './entreprise.html',
  styleUrl: './entreprise.scss',
})
export class Entreprise {
  private readonly api = inject(EntrepriseApi);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly partnerBook = inject(PartnerBook);
  protected readonly auth = inject(AuthService);
  protected readonly context = inject(CompanyContext);

  protected readonly toast = signal<string | null>(null);

  // ---------- Fiche entreprise ----------
  /** null = fermé, 'new' = création, Company = modification */
  protected readonly companyFormTarget = signal<Company | 'new' | null>(null);
  protected readonly companyError = signal<string | null>(null);
  protected readonly companySaving = signal(false);
  protected readonly companyForm = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(150)]],
    taxId: ['', [Validators.required, Validators.maxLength(40)]],
    initialBalance: [0, Validators.required],
  });

  // ---------- Paramètres ----------
  protected readonly settings = signal<CompanySettings | null>(null);
  protected readonly settingsState = signal<'loading' | 'ready' | 'missing' | 'error'>('loading');
  protected readonly settingsError = signal<string | null>(null);
  protected readonly settingsSaving = signal(false);
  protected readonly settingsForm = this.fb.group({
    minCashThreshold: [0, [Validators.required, Validators.min(0)]],
    concentrationPercent: [35, [Validators.required, Validators.min(0), Validators.max(100)]],
    maxOutflowPerPeriod: [0, [Validators.required, Validators.min(0)]],
  });

  // ---------- Partenaires ----------
  protected readonly partnerError = signal<string | null>(null);
  protected readonly partnerSaving = signal(false);
  protected readonly partnerForm = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(150)]],
    type: this.fb.control<PartnerType>('CLIENT'),
  });
  protected readonly lookupForm = this.fb.group({
    id: ['', [Validators.required, Validators.pattern(UUID_PATTERN)]],
  });
  protected readonly partners = computed(() => this.partnerBook.forCompany(this.context.companyId()));
  protected readonly copiedId = signal<string | null>(null);

  constructor() {
    // Recharge les paramètres à chaque changement d'entreprise
    effect(() => {
      const id = this.context.companyId();
      if (id) {
        this.loadSettings(id);
      }
    });
    // Le COLLABORATEUR voit les paramètres en lecture seule
    effect(() => {
      if (this.auth.isAdmin()) {
        this.settingsForm.enable();
      } else {
        this.settingsForm.disable();
      }
    });
  }

  // ---------- Fiche entreprise ----------
  protected openCompanyForm(target: Company | 'new'): void {
    this.companyError.set(null);
    if (target === 'new') {
      this.companyForm.reset({ name: '', taxId: '', initialBalance: 0 });
    } else {
      this.companyForm.reset({
        name: target.name,
        taxId: target.taxId,
        initialBalance: Number(target.initialBalance),
      });
    }
    this.companyFormTarget.set(target);
  }

  protected saveCompany(): void {
    if (this.companyForm.invalid) {
      this.companyForm.markAllAsTouched();
      return;
    }
    const target = this.companyFormTarget();
    const body = this.companyForm.getRawValue();
    body.name = body.name.trim();
    body.taxId = body.taxId.trim();
    const call =
      target && target !== 'new'
        ? this.api.updateCompany(target.id, body)
        : this.api.createCompany(body);

    this.companySaving.set(true);
    call.subscribe({
      next: (company) => {
        this.companySaving.set(false);
        this.context.upsert(company);
        this.context.select(company.id);
        this.companyFormTarget.set(null);
        this.showToast(target === 'new' ? `Entreprise « ${company.name} » créée.` : 'Fiche mise à jour.');
      },
      error: (err) => {
        this.companySaving.set(false);
        this.companyError.set(httpErrorMessage(err));
      },
    });
  }

  protected deleteCompany(company: Company): void {
    if (!confirm(`Supprimer l'entreprise « ${company.name} » ? Cette action est définitive.`)) {
      return;
    }
    this.api.deleteCompany(company.id).subscribe({
      next: () => {
        this.context.remove(company.id);
        this.showToast(`Entreprise « ${company.name} » supprimée.`);
      },
      error: (err) => this.showToast(httpErrorMessage(err)),
    });
  }

  // ---------- Paramètres ----------
  private loadSettings(companyId: string): void {
    this.settingsState.set('loading');
    this.settingsError.set(null);
    this.api.getSettings(companyId).subscribe({
      next: (s) => {
        this.settings.set(s);
        this.settingsForm.reset({
          minCashThreshold: Number(s.minCashThreshold),
          concentrationPercent: Number(s.concentrationPercent),
          maxOutflowPerPeriod: Number(s.maxOutflowPerPeriod),
        });
        this.settingsState.set('ready');
      },
      error: (err: unknown) => {
        this.settings.set(null);
        if (err instanceof HttpErrorResponse && err.status === 404) {
          this.settingsForm.reset({ minCashThreshold: 0, concentrationPercent: 35, maxOutflowPerPeriod: 0 });
          this.settingsState.set('missing');
        } else {
          this.settingsError.set(httpErrorMessage(err));
          this.settingsState.set('error');
        }
      },
    });
  }

  protected saveSettings(): void {
    const companyId = this.context.companyId();
    if (!companyId || this.settingsForm.invalid) {
      this.settingsForm.markAllAsTouched();
      return;
    }
    const v = this.settingsForm.getRawValue();
    this.settingsSaving.set(true);
    this.settingsError.set(null);
    this.api
      .saveSettings(companyId, {
        minCashThreshold: Number(v.minCashThreshold),
        concentrationPercent: Number(v.concentrationPercent),
        maxOutflowPerPeriod: Number(v.maxOutflowPerPeriod),
      })
      .subscribe({
        next: (s) => {
          this.settingsSaving.set(false);
          this.settings.set(s);
          this.settingsState.set('ready');
          this.settingsForm.markAsPristine();
          this.showToast('Paramètres financiers enregistrés.');
        },
        error: (err) => {
          this.settingsSaving.set(false);
          this.settingsError.set(httpErrorMessage(err));
        },
      });
  }

  // ---------- Partenaires ----------
  protected createPartner(): void {
    const companyId = this.context.companyId();
    if (!companyId || this.partnerForm.invalid) {
      this.partnerForm.markAllAsTouched();
      return;
    }
    const v = this.partnerForm.getRawValue();
    this.partnerSaving.set(true);
    this.partnerError.set(null);
    this.api.createPartner({ companyId, name: v.name.trim(), type: v.type }).subscribe({
      next: (p) => {
        this.partnerSaving.set(false);
        this.partnerBook.add(p);
        this.partnerForm.reset({ name: '', type: v.type });
        this.showToast(`Partenaire « ${p.name} » créé.`);
      },
      error: (err) => {
        this.partnerSaving.set(false);
        this.partnerError.set(httpErrorMessage(err));
      },
    });
  }

  /** Retrouver un partenaire existant (GET /api/partners/{id}) et l'ajouter au carnet. */
  protected lookupPartner(): void {
    if (this.lookupForm.invalid) {
      this.lookupForm.markAllAsTouched();
      return;
    }
    this.partnerError.set(null);
    this.api.findPartner(this.lookupForm.getRawValue().id.trim()).subscribe({
      next: (p) => {
        if (p.companyId !== this.context.companyId()) {
          this.partnerError.set('Ce partenaire appartient à une autre entreprise.');
          return;
        }
        this.partnerBook.add(p);
        this.lookupForm.reset();
        this.showToast(`Partenaire « ${p.name} » ajouté à la liste.`);
      },
      error: (err) => this.partnerError.set(httpErrorMessage(err)),
    });
  }

  protected forgetPartner(p: Partner): void {
    this.partnerBook.remove(p.id);
  }

  protected async copy(id: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(id);
      this.copiedId.set(id);
      setTimeout(() => this.copiedId.set(null), 1500);
    } catch {
      this.showToast(id);
    }
  }

  private showToast(message: string): void {
    this.toast.set(message);
    setTimeout(() => this.toast.set(null), 3500);
  }
}
