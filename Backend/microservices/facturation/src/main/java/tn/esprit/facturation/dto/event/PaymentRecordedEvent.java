package tn.esprit.facturation.dto.event;

import tn.esprit.facturation.entity.Invoice;
import tn.esprit.facturation.entity.InvoiceStatus;
import tn.esprit.facturation.entity.InvoiceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Événement envoyé dans la queue paymentRecordedQueue,
 * quand un règlement est enregistré sur une facture émise.
 * Consommé par MS3 Trésorerie : enregistre le montant réglé et met à jour le mouvement prévu.
 *
 * Contrat partagé : MS3 doit utiliser les mêmes noms de champs.
 */
public record PaymentRecordedEvent(
        UUID eventId,              // identifiant unique -> idempotence côté consommateur
        String type,               // "PaymentRecorded"
        Instant occurredAt,
        UUID companyId,
        UUID invoiceId,
        InvoiceType invoiceType,   // CUSTOMER -> encaissement (IN), SUPPLIER -> décaissement (OUT)
        BigDecimal amount,         // montant de CE règlement
        LocalDate paymentDate,
        LocalDate dueDate,         // échéance de la facture -> date du reste à payer
        BigDecimal remainingAmount, // reste à payer après ce règlement
        InvoiceStatus invoiceStatus // PARTIALLY_PAID ou PAID
) {
    public static final String TYPE = "PaymentRecorded";

    /** À appeler après mise à jour de paidAmount et du statut de la facture */
    public static PaymentRecordedEvent from(Invoice invoice, BigDecimal amount, LocalDate paymentDate) {
        return new PaymentRecordedEvent(
                UUID.randomUUID(),
                TYPE,
                Instant.now(),
                invoice.getCompanyId(),
                invoice.getId(),
                invoice.getType(),
                amount,
                paymentDate,
                invoice.getDueDate(),
                invoice.remainingAmount(),
                invoice.getStatus());
    }
}
