package tn.esprit.risques.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record Entreprise(UUID id, String name, String taxId,
                         BigDecimal initialBalance, String currency) {}