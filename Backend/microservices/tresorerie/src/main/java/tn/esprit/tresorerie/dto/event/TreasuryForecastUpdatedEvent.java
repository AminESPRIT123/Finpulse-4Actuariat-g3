package tn.esprit.tresorerie.dto.event;

import java.time.Instant;
import java.util.UUID;

public record TreasuryForecastUpdatedEvent(
        UUID eventId,
        String type,
        Instant occurredAt,
        UUID companyId
) {
    public static final String TYPE = "TreasuryForecastUpdated";

    public static TreasuryForecastUpdatedEvent forCompany(UUID companyId) {
        return new TreasuryForecastUpdatedEvent(
                UUID.randomUUID(),
                TYPE,
                Instant.now(),
                companyId);
    }
}
