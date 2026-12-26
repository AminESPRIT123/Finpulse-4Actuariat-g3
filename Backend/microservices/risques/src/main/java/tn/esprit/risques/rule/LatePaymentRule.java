package tn.esprit.risques.rule;

import org.springframework.stereotype.Component;
import tn.esprit.risques.dto.Facture;
import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskSeverity;
import tn.esprit.risques.entity.RiskType;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class LatePaymentRule implements RiskRule {

    @Override
    public List<RiskAlert> evaluate(RiskContext ctx) {
        if (ctx.overdueInvoices() == null) {
            return List.of();
        }
        LocalDate today = LocalDate.now();
        List<RiskAlert> alerts = new ArrayList<>();

        for (Facture f : ctx.overdueInvoices()) {
            if (f.dueDate() == null || f.remainingAmount() == null || f.remainingAmount().signum() <= 0) {
                continue;
            }
            long daysLate = ChronoUnit.DAYS.between(f.dueDate(), today);
            if (daysLate <= 0) {
                continue;
            }
            RiskSeverity severity = daysLate > 30 ? RiskSeverity.HIGH
                    : daysLate > 7 ? RiskSeverity.MEDIUM : RiskSeverity.LOW;

            Map<String, Object> factors = new LinkedHashMap<>();
            factors.put("name", "daysLate");
            factors.put("value", daysLate);
            factors.put("threshold", 0);
            factors.put("remainingAmount", f.remainingAmount());

            String message = "Facture " + f.reference() + " (" + f.partnerName() + ") en retard de "
                    + daysLate + " jour(s), reste à payer " + f.remainingAmount();

            alerts.add(RiskRule.alert(ctx.forecast().companyId(), RiskType.LATE_PAYMENT,
                    severity, message, factors, f.id()));
        }
        return alerts;
    }
}