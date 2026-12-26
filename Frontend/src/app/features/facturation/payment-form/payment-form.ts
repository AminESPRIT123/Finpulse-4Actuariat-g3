import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MoneyPipe } from '../../../shared/money.pipe';
import { httpErrorMessage } from '../../../shared/http-error';
import { InvoiceService } from '../invoice.service';
import { Invoice, METHOD_LABEL, PaymentMethod } from '../invoice.model';

function today(): string {
  const d = new Date();
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}

/** Saisie d'un règlement sur une facture émise (POST /api/invoices/{id}/payments). */
@Component({
  selector: 'fp-payment-form',
  imports: [ReactiveFormsModule, MoneyPipe],
  templateUrl: './payment-form.html',
  styleUrl: './payment-form.scss',
})
export class PaymentForm implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly invoiceService = inject(InvoiceService);

  readonly invoice = input.required<Invoice>();
  readonly saved = output<Invoice>();
  readonly cancelled = output<void>();

  protected readonly methods = Object.entries(METHOD_LABEL) as [PaymentMethod, string][];
  protected readonly today = today();
  protected readonly submitting = signal(false);
  protected readonly submitError = signal<string | null>(null);

  protected readonly form = this.fb.group({
    amount: [0, [Validators.required, Validators.min(0.001)]],
    paymentDate: [this.today, Validators.required],
    method: this.fb.control<PaymentMethod>('TRANSFER'),
    reference: ['', Validators.maxLength(60)],
  });

  ngOnInit(): void {
    const remaining = Number(this.invoice().remainingAmount);
    this.form.controls.amount.setValue(remaining);
    this.form.controls.amount.addValidators(Validators.max(remaining));
  }

  protected setFull(): void {
    this.form.controls.amount.setValue(Number(this.invoice().remainingAmount));
  }

  protected submit(): void {
    this.submitError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    if (v.paymentDate < this.invoice().issueDate || v.paymentDate > this.today) {
      this.submitError.set('La date doit être comprise entre la date d’émission et aujourd’hui.');
      return;
    }

    this.submitting.set(true);
    this.invoiceService
      .recordPayment(this.invoice().id, {
        amount: Number(v.amount),
        paymentDate: v.paymentDate,
        method: v.method,
        reference: v.reference.trim() || undefined,
      })
      .subscribe({
        next: (updated) => {
          this.submitting.set(false);
          this.saved.emit(updated);
        },
        error: (err) => {
          this.submitting.set(false);
          this.submitError.set(httpErrorMessage(err));
        },
      });
  }
}
