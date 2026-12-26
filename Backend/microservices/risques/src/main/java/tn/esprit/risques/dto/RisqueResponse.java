package tn.esprit.risques.dto;

import tn.esprit.risques.entity.RiskSeverity;
import tn.esprit.risques.entity.RiskStatus;
import tn.esprit.risques.entity.RiskType;

public record RisqueResponse(
        Long id,
        RiskType type,
        RiskSeverity severity,
        RiskStatus status,
        String message,
        Entreprise entreprise,
        Facture facture
) {}