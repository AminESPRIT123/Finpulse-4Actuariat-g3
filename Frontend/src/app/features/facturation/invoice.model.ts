/** Modèles alignés sur les DTO de MS2 (tn.esprit.facturation.dto). */

export type InvoiceStatus = 'DRAFT' | 'PENDING' | 'PARTIALLY_PAID' | 'PAID' | 'OVERDUE';
export type InvoiceType = 'CUSTOMER' | 'SUPPLIER';

export interface InvoiceLine {
  id: string;
  description: string;
  quantity: number;
  unitPrice: number;
  vatRate: number;
  amountInclVat: number;
}

export type PaymentMethod = 'TRANSFER' | 'CHECK' | 'CASH' | 'CARD';

export interface Payment {
  id: string;
  amount: number;
  paymentDate: string;
  method: PaymentMethod;
  reference: string | null;
}

export interface PaymentRequest {
  amount: number;
  paymentDate: string;
  method: PaymentMethod;
  reference?: string;
}

export const METHOD_LABEL: Record<PaymentMethod, string> = {
  TRANSFER: 'Virement',
  CHECK: 'Chèque',
  CASH: 'Espèces',
  CARD: 'Carte',
};

export interface Invoice {
  id: string;
  reference: string;
  companyId: string;
  partnerId: string;
  partnerName: string;
  type: InvoiceType;
  issueDate: string; // yyyy-MM-dd
  dueDate: string;
  totalAmount: number;
  paidAmount: number;
  remainingAmount: number;
  status: InvoiceStatus;
  lines: InvoiceLine[];
  payments: Payment[];
}

export interface InvoiceLineRequest {
  description: string;
  quantity: number;
  unitPrice: number;
  vatRate: number;
}

export interface InvoiceRequest {
  companyId: string;
  partnerId: string;
  type: InvoiceType;
  issueDate: string;
  dueDate: string;
  lines: InvoiceLineRequest[];
}

/** Libellé et couleur de pastille pour chaque statut. */
export const STATUS_META: Record<InvoiceStatus, { label: string; chip: string; dot: string }> = {
  DRAFT: { label: 'Brouillon', chip: 'fp-chip--neutral', dot: '#a99bd0' },
  PENDING: { label: 'Émise', chip: 'fp-chip--violet', dot: '#7c3aed' },
  PARTIALLY_PAID: { label: 'Partielle', chip: 'fp-chip--warning', dot: '#ea8a0c' },
  PAID: { label: 'Payée', chip: 'fp-chip--success', dot: '#16a34a' },
  OVERDUE: { label: 'En retard', chip: 'fp-chip--danger', dot: '#dc2626' },
};

export const STATUS_ORDER: InvoiceStatus[] = ['DRAFT', 'PENDING', 'PARTIALLY_PAID', 'PAID', 'OVERDUE'];

export const TYPE_LABEL: Record<InvoiceType, string> = {
  CUSTOMER: 'Client',
  SUPPLIER: 'Fournisseur',
};
