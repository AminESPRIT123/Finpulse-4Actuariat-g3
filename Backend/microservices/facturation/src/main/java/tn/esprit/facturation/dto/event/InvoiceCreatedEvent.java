package tn.esprit.facturation.dto.event;

import tn.esprit.facturation.entity.Invoice;
import tn.esprit.facturation.entity.InvoiceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Événement envoyé dans la queue invoiceCreatedQueue,
 * quand une facture est créée (InvoiceService.create).
 * Consommé par MS3 Trésorerie : crée un mouvement PREVU.
 *
 * Contrat partagé : MS3 doit utiliser les mêmes noms de champs.
 */
public record InvoiceCreatedEvent(
        UUID eventId,            // identifiant unique -> idempotence côté consommateur
        String type,             // "InvoiceCreated"
        Instant occurredAt,
        UUID companyId,
        UUID invoiceId,
        String reference,
        InvoiceType invoiceType, // CUSTOMER -> encaissement (IN), SUPPLIER -> décaissement (OUT)
        BigDecimal amount,       // montant TTC de la facture
        LocalDate dueDate        // date prévue du mouvement de trésorerie
) {
    public static final String TYPE = "InvoiceCreated";

    public static InvoiceCreatedEvent from(Invoice invoice) {
        return new InvoiceCreatedEvent(
                UUID.randomUUID(),
                TYPE,
                Instant.now(),
                invoice.getCompanyId(),
                invoice.getId(),
                invoice.getReference(),
                invoice.getType(),
                invoice.getTotalAmount(),
                invoice.getDueDate());
    }
}
