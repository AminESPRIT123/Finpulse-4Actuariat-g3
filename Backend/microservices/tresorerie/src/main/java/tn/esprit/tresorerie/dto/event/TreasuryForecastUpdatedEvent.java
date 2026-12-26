package tn.esprit.tresorerie.dto.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TreasuryForecastUpdatedEvent(
        UUID eventId,
        UUID companyId,
        Integer horizonDays,
        BigDecimal minProjectedBalance,
        LocalDate minDate,
        Instant generatedAt
) {
    public static TreasuryForecastUpdatedEvent forCompany(
            UUID companyId,
            int horizonDays,
            BigDecimal minProjectedBalance,
            LocalDate minDate) {
        return new TreasuryForecastUpdatedEvent(
                UUID.randomUUID(),
                companyId,
                horizonDays,
                minProjectedBalance,
                minDate,
                Instant.now());
    }
}
