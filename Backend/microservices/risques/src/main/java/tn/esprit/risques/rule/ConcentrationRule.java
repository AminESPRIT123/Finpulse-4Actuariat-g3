package tn.esprit.risques.rule;

import org.springframework.stereotype.Component;
import tn.esprit.risques.dto.Facture;
import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskSeverity;
import tn.esprit.risques.entity.RiskType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class ConcentrationRule implements RiskRule {

    @Override
    public List<RiskAlert> evaluate(RiskContext ctx) {
        if (ctx.overdueInvoices() == null || ctx.settings() == null
                || ctx.settings().concentrationPercent() == null) {
            return List.of();
        }

        Map<UUID, BigDecimal> totalByClient = new LinkedHashMap<>();
        Map<UUID, String> nameByClient = new LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Facture f : ctx.overdueInvoices()) {
            if (!"CUSTOMER".equals(f.type()) || f.partnerId() == null
                    || f.remainingAmount() == null || f.remainingAmount().signum() <= 0) {
                continue;
            }
            totalByClient.merge(f.partnerId(), f.remainingAmount(), BigDecimal::add);
            nameByClient.putIfAbsent(f.partnerId(), f.partnerName());
            total = total.add(f.remainingAmount());
        }
        if (total.signum() <= 0) {
            return List.of();
        }

        UUID topClient = null;
        BigDecimal topAmount = BigDecimal.ZERO;
        for (Map.Entry<UUID, BigDecimal> e : totalByClient.entrySet()) {
            if (e.getValue().compareTo(topAmount) > 0) {
                topAmount = e.getValue();
                topClient = e.getKey();
            }
        }

        BigDecimal share = topAmount.multiply(new BigDecimal("100"))
                .divide(total, 2, RoundingMode.HALF_UP);
        BigDecimal limit = ctx.settings().concentrationPercent();

        if (share.compareTo(limit) <= 0) {
            return List.of();
        }

        RiskSeverity severity = share.compareTo(new BigDecimal("80")) >= 0
                ? RiskSeverity.HIGH : RiskSeverity.MEDIUM;

        Map<String, Object> factors = new LinkedHashMap<>();
        factors.put("name", "clientSharePercent");
        factors.put("value", share);
        factors.put("threshold", limit);
        factors.put("partnerId", topClient.toString());

        String message = "Le client " + nameByClient.get(topClient) + " représente " + share
                + "% des créances échues (seuil " + limit + "%)";

        return List.of(RiskRule.alert(ctx.forecast().companyId(), RiskType.CLIENT_CONCENTRATION,
                severity, message, factors, null));
    }
}