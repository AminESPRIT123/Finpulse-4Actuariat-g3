package tn.esprit.tresorerie.dto.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record InvoiceCreatedEvent(
        UUID eventId,
        String type,
        Instant occurredAt,
        UUID companyId,
        UUID invoiceId,
        String reference,
        String invoiceType,
        BigDecimal amount,
        LocalDate dueDate
) {}
