package tn.esprit.risques.dto.event;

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
) {}