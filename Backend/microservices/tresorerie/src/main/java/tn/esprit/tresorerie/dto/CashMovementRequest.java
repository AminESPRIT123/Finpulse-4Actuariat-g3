package tn.esprit.tresorerie.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tn.esprit.tresorerie.entity.MovementStatus;
import tn.esprit.tresorerie.entity.MovementType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CashMovementRequest(
        @NotNull(message = "companyId est obligatoire")
        UUID companyId,

        @NotNull(message = "type est obligatoire (INFLOW ou OUTFLOW)")
        MovementType type,

        @NotNull(message = "amount est obligatoire")
        @Positive(message = "amount doit être strictement positif")
        BigDecimal amount,

        @NotNull(message = "date est obligatoire")
        LocalDate date,

        @NotNull(message = "status est obligatoire (EXPECTED ou REALIZED)")
        MovementStatus status
) {}