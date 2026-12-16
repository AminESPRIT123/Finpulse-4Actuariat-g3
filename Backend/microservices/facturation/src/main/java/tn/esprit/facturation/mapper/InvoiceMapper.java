package tn.esprit.facturation.mapper;

import tn.esprit.facturation.dto.InvoiceLineRequest;
import tn.esprit.facturation.dto.InvoiceLineResponse;
import tn.esprit.facturation.dto.InvoiceRequest;
import tn.esprit.facturation.dto.InvoiceResponse;
import tn.esprit.facturation.dto.PaymentRequest;
import tn.esprit.facturation.dto.PaymentResponse;
import tn.esprit.facturation.entity.Invoice;
import tn.esprit.facturation.entity.InvoiceLine;
import tn.esprit.facturation.entity.Payment;

/**
 * Conversions DTO <-> entité, regroupées hors du service (comme JobMapper dans les ateliers).
 */
public final class InvoiceMapper {

    private InvoiceMapper() { }   // classe utilitaire : pas d'instance

    /** Requête JSON -> entité (le nom du partenaire vient de MS1) */
    public static void updateEntity(Invoice invoice, InvoiceRequest request, String partnerName) {
        invoice.setCompanyId(request.companyId());
        invoice.setPartnerId(request.partnerId());
        invoice.setPartnerName(partnerName);   // copie figée au moment de la création
        invoice.setType(request.type());
        invoice.setIssueDate(request.issueDate());
        invoice.setDueDate(request.dueDate());
        invoice.replaceLines(request.lines().stream().map(InvoiceMapper::toEntity).toList());
    }

    public static InvoiceLine toEntity(InvoiceLineRequest line) {
        return new InvoiceLine(line.description(), line.quantity(), line.unitPrice(), line.vatRate());
    }

    /** Entité -> réponse JSON */
    public static InvoiceResponse toResponse(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getReference(),
                invoice.getCompanyId(),
                invoice.getPartnerId(),
                invoice.getPartnerName(),
                invoice.getType(),
                invoice.getIssueDate(),
                invoice.getDueDate(),
                invoice.getTotalAmount(),
                invoice.getPaidAmount(),
                invoice.remainingAmount(),
                invoice.getStatus(),
                invoice.getLines().stream().map(InvoiceMapper::toResponse).toList(),
                invoice.getPayments().stream().map(InvoiceMapper::toResponse).toList());
    }

    public static PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getAmount(), payment.getPaymentDate(),
                payment.getMethod(), payment.getReference());
    }

    /** Requête JSON -> règlement */
    public static Payment toEntity(PaymentRequest request) {
        String reference = request.reference() == null || request.reference().isBlank()
                ? null : request.reference().trim();
        return new Payment(request.amount(), request.paymentDate(), request.method(), reference);
    }

    public static InvoiceLineResponse toResponse(InvoiceLine line) {
        return new InvoiceLineResponse(line.getId(), line.getDescription(), line.getQuantity(),
                line.getUnitPrice(), line.getVatRate(), line.amountInclVat());
    }
}
