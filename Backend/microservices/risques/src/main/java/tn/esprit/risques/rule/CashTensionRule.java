package tn.esprit.risques.rule;

import org.springframework.stereotype.Component;
import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskSeverity;
import tn.esprit.risques.entity.RiskType;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CashTensionRule implements RiskRule {

    @Override
    public List<RiskAlert> evaluate(RiskContext ctx) {
        if (ctx.settings() == null || ctx.settings().minCashThreshold() == null) {
            return List.of();
        }
        BigDecimal min = ctx.forecast().minProjectedBalance();
        BigDecimal threshold = ctx.settings().minCashThreshold();

        if (min == null || min.compareTo(threshold) >= 0) {
            return List.of();
        }

        RiskSeverity severity = min.compareTo(threshold.multiply(new BigDecimal("0.5"))) <= 0
                ? RiskSeverity.HIGH : RiskSeverity.MEDIUM;

        Map<String, Object> factors = new LinkedHashMap<>();
        factors.put("name", "minProjectedBalance");
        factors.put("value", min);
        factors.put("threshold", threshold);
        factors.put("minDate", String.valueOf(ctx.forecast().minDate()));
        factors.put("horizonDays", ctx.forecast().horizonDays());

        String message = "Solde projeté minimal de " + min + " prévu le "
                + ctx.forecast().minDate() + ", sous le seuil de " + threshold;

        return List.of(RiskRule.alert(ctx.forecast().companyId(), RiskType.CASH_TENSION,
                severity, message, factors, null));
    }
}