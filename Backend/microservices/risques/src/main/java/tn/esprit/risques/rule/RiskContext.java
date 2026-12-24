package tn.esprit.risques.rule;

import tn.esprit.risques.dto.CompanySettings;
import tn.esprit.risques.dto.Facture;
import tn.esprit.risques.dto.event.TreasuryForecastUpdatedEvent;

import java.util.List;

/** Données d'une évaluation. settings ou overdueInvoices sont null si le service distant est indisponible. */
public record RiskContext(
        TreasuryForecastUpdatedEvent forecast,
        CompanySettings settings,
        List<Facture> overdueInvoices
) {}