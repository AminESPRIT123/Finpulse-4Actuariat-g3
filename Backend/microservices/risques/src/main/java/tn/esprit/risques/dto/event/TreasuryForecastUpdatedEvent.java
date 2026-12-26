package tn.esprit.risques.dto.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TreasuryForecastUpdatedEvent(
        UUID eventId,
        UUID companyId,
        Integer horizonDays,
        BigDecimal minProjectedBalance,
        LocalDate minDate,
        Instant generatedAt
) {}