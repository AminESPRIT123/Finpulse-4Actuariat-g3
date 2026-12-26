import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import {
  AbstractControl,
  FormArray,
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { toSignal } from '@angular/core/rxjs-interop';
import { MoneyPipe } from '../../../shared/money.pipe';
import { httpErrorMessage } from '../../../shared/http-error';
import { CompanyContext } from '../../../core/company-context.service';
import { PartnerBook } from '../../../core/partner-book.service';
import { InvoiceService } from '../invoice.service';
import { Invoice, InvoiceRequest, InvoiceType } from '../invoice.model';

export interface KnownPartner {
  id: string;
  name: string;
  companyId: string;
}

type LineForm = FormGroup<{
  description: FormControl<string>;
  quantity: FormControl<number>;
  unitPrice: FormControl<number>;
  vatRate: FormControl<number>;
}>;

const OTHER_PARTNER = '__other__';
const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** Échéance ≥ date d'émission (même règle que MS2). */
function datesInOrder(group: AbstractControl): ValidationErrors | null {
  const issue = group.get('issueDate')?.value;
  const due = group.get('dueDate')?.value;
  return issue && due && due < issue ? { datesOrder: true } : null;
}

function isoDate(date: Date): string {
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
}

@Component({
  selector: 'fp-invoice-form',
  imports: [ReactiveFormsModule, MoneyPipe],
  templateUrl: './invoice-form.html',
  styleUrl: './invoice-form.scss',
})
export class InvoiceForm implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly invoiceService = inject(InvoiceService);
  protected readonly context = inject(CompanyContext);
  private readonly partnerBook = inject(PartnerBook);

  /** null = création ; sinon brouillon à modifier */
  readonly invoice = input<Invoice | null>(null);
  readonly knownPartners = input<KnownPartner[]>([]);
  readonly saved = output<Invoice>();
  readonly cancelled = output<void>();

  protected readonly otherPartner = OTHER_PARTNER;
  protected readonly submitting = signal(false);
  protected readonly submitError = signal<string | null>(null);
  protected readonly submitted = signal(false);

  protected readonly form = this.fb.group(
    {
      companyId: ['', Validators.required],
      partnerChoice: ['', Validators.required],
      partnerId: ['', Validators.pattern(UUID_PATTERN)],
      type: this.fb.control<InvoiceType>('CUSTOMER'),
      issueDate: [isoDate(new Date()), Validators.required],
      dueDate: [isoDate(new Date(Date.now() + 30 * 86400000)), Validators.required],
      lines: this.fb.array<LineForm>([]),
    },
    { validators: datesInOrder },
  );

  private readonly formValue = toSignal(this.form.valueChanges, { initialValue: this.form.getRawValue() });

  protected readonly isEdit = computed(() => this.invoice() !== null);

  /** Partenaires déjà facturés + partenaires créés depuis l'écran MS1 (carnet local). */
  protected readonly partnerOptions = computed(() => {
    const companyId = this.formValue().companyId ?? null;
    const map = new Map<string, KnownPartner>();
    this.knownPartners()
      .filter((p) => p.companyId === companyId)
      .forEach((p) => map.set(p.id, p));
    this.partnerBook
      .forCompany(companyId)
      .forEach((p) => map.set(p.id, { id: p.id, name: p.name, companyId: p.companyId }));
    return [...map.values()].sort((a, b) => a.name.localeCompare(b.name));
  });

  protected readonly totals = computed(() => {
    let ht = 0;
    let ttc = 0;
    for (const l of this.formValue().lines ?? []) {
      const lineHt = (Number(l.quantity) || 0) * (Number(l.unitPrice) || 0);
      ht += lineHt;
      ttc += lineHt * (1 + (Number(l.vatRate) || 0) / 100);
    }
    return { ht, vat: ttc - ht, ttc };
  });

  get lines(): FormArray<LineForm> {
    return this.form.controls.lines;
  }

  ngOnInit(): void {
    const inv = this.invoice();
    if (inv) {
      this.form.patchValue({
        companyId: inv.companyId,
        partnerChoice: inv.partnerId,
        type: inv.type,
        issueDate: inv.issueDate,
        dueDate: inv.dueDate,
      });
      inv.lines.forEach((l) => this.addLine(l.description, l.quantity, Number(l.unitPrice), Number(l.vatRate)));
    } else {
      // Entreprise courante (barre du haut ; claim companyId du JWT avec Keycloak)
      this.form.controls.companyId.setValue(this.context.companyId() ?? '');
      this.addLine();
    }

    // « Autre » : l'identifiant MS1 devient obligatoire
    this.form.controls.partnerChoice.valueChanges.subscribe((choice) => {
      const ctrl = this.form.controls.partnerId;
      ctrl.setValidators(
        choice === OTHER_PARTNER ? [Validators.required, Validators.pattern(UUID_PATTERN)] : [],
      );
      ctrl.updateValueAndValidity();
    });
  }

  protected addLine(description = '', quantity = 1, unitPrice = 0, vatRate = 19): void {
    this.lines.push(
      this.fb.group({
        description: [description, Validators.required],
        quantity: [quantity, [Validators.required, Validators.min(1)]],
        unitPrice: [unitPrice, [Validators.required, Validators.min(0)]],
        vatRate: [vatRate, [Validators.required, Validators.min(0)]],
      }),
    );
  }

  protected removeLine(index: number): void {
    if (this.lines.length > 1) {
      this.lines.removeAt(index);
    }
  }

  protected invalid(ctrl: AbstractControl): boolean {
    return ctrl.invalid && (ctrl.touched || this.submitted());
  }

  protected submit(): void {
    this.submitted.set(true);
    this.submitError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const v = this.form.getRawValue();
    const request: InvoiceRequest = {
      companyId: v.companyId,
      partnerId: v.partnerChoice === OTHER_PARTNER ? v.partnerId.trim() : v.partnerChoice,
      type: v.type,
      issueDate: v.issueDate,
      dueDate: v.dueDate,
      lines: v.lines.map((l) => ({
        description: l.description.trim(),
        quantity: Number(l.quantity),
        unitPrice: Number(l.unitPrice),
        vatRate: Number(l.vatRate),
      })),
    };

    const inv = this.invoice();
    const call = inv ? this.invoiceService.update(inv.id, request) : this.invoiceService.create(request);

    this.submitting.set(true);
    call.subscribe({
      next: (result) => {
        this.submitting.set(false);
        this.saved.emit(result);
      },
      error: (err) => {
        this.submitting.set(false);
        this.submitError.set(httpErrorMessage(err));
      },
    });
  }
}
