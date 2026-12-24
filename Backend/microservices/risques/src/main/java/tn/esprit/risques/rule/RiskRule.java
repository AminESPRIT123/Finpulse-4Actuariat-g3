package tn.esprit.risques.rule;

import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskSeverity;
import tn.esprit.risques.entity.RiskStatus;
import tn.esprit.risques.entity.RiskType;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface RiskRule {

    List<RiskAlert> evaluate(RiskContext context);

    static RiskAlert alert(UUID companyId, RiskType type, RiskSeverity severity,
                           String message, Map<String, Object> factors, UUID factureId) {
        RiskAlert alert = new RiskAlert();
        alert.setCompanyId(companyId);
        alert.setFactureId(factureId);
        alert.setType(type);
        alert.setSeverity(severity);
        alert.setStatus(RiskStatus.OPEN);
        alert.setMessage(message);
        alert.setFactors(factors);
        return alert;
    }
}