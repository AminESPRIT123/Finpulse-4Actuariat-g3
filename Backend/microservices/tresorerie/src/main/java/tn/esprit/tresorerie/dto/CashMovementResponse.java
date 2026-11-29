package tn.esprit.tresorerie.dto;

import tn.esprit.tresorerie.entity.MovementStatus;
import tn.esprit.tresorerie.entity.MovementType;
import tn.esprit.tresorerie.entity.SourceType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CashMovementResponse(
        UUID id,
        UUID companyId,
        MovementType type,
        BigDecimal amount,
        LocalDate date,
        MovementStatus status,
        SourceType sourceType,
        UUID sourceId
) {}