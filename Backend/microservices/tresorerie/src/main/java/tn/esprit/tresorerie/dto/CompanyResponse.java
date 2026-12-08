package tn.esprit.tresorerie.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CompanyResponse(
        UUID id,
        String name,
        String taxId,
        BigDecimal initialBalance,
        String currency,
        Instant createdAt
) {}
