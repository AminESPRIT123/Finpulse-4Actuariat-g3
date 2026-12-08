package tn.esprit.risques.dto;

public record RisqueResponse(Long id,
                             RiskType type,
                             RiskSeverity severity,
                             RiskStatus status,
                             String message,
                             Entreprise entreprise,
                             Facture facture) {}