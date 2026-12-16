package tn.esprit.risques.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record FactureLigne(
        UUID id,
        String description,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal vatRate,
        BigDecimal amountInclVat
) {}