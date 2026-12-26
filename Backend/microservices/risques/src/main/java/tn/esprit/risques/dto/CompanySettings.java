package tn.esprit.risques.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CompanySettings(
        UUID companyId,
        BigDecimal minCashThreshold,
        BigDecimal concentrationPercent,
        BigDecimal maxOutflowPerPeriod
) {}