package tn.esprit.tresorerie.dto.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Publié par MS2 Facturation à chaque règlement (mêmes noms de champs des deux côtés). */
public record PaymentRecordedEvent(
        UUID eventId,
        String type,
        Instant occurredAt,
        UUID companyId,
        UUID invoiceId,
        String invoiceType,
        BigDecimal amount,
        LocalDate paymentDate,
        LocalDate dueDate,
        BigDecimal remainingAmount,
        String invoiceStatus
) {}
