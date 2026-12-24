package tn.esprit.risques.dto.event;

import tn.esprit.risques.entity.RiskSeverity;
import tn.esprit.risques.entity.RiskType;

import java.time.Instant;
import java.util.UUID;

public record RiskAlertCreatedEvent(
        UUID eventId,
        Long alertId,
        UUID companyId,
        RiskType type,
        RiskSeverity severity,
        String message,
        Instant detectedAt
) {}