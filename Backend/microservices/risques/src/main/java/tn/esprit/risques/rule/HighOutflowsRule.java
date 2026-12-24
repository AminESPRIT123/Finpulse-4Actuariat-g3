package tn.esprit.risques.rule;

import org.springframework.stereotype.Component;
import tn.esprit.risques.dto.Facture;
import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskSeverity;
import tn.esprit.risques.entity.RiskType;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class HighOutflowsRule implements RiskRule {

    @Override
    public List<RiskAlert> evaluate(RiskContext ctx) {
        if (ctx.overdueInvoices() == null || ctx.settings() == null
                || ctx.settings().maxOutflowPerPeriod() == null) {
            return List.of();
        }

        BigDecimal outflows = BigDecimal.ZERO;
        for (Facture f : ctx.overdueInvoices()) {
            if ("SUPPLIER".equals(f.type()) && f.remainingAmount() != null
                    && f.remainingAmount().signum() > 0) {
                outflows = outflows.add(f.remainingAmount());
            }
        }

        BigDecimal max = ctx.settings().maxOutflowPerPeriod();
        if (outflows.compareTo(max) <= 0) {
            return List.of();
        }

        RiskSeverity severity = outflows.compareTo(max.multiply(new BigDecimal("1.5"))) > 0
                ? RiskSeverity.HIGH : RiskSeverity.MEDIUM;

        Map<String, Object> factors = new LinkedHashMap<>();
        factors.put("name", "supplierOutflows");
        factors.put("value", outflows);
        factors.put("threshold", max);

        String message = "Sorties prévues vers les fournisseurs de " + outflows
                + ", au-dessus de la limite de " + max;

        return List.of(RiskRule.alert(ctx.forecast().companyId(), RiskType.HIGH_OUTFLOWS,
                severity, message, factors, null));
    }
}