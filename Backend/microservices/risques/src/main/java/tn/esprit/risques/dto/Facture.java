package tn.esprit.risques.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record Facture(UUID id, BigDecimal amount, String status, LocalDate dueDate) {}