
package tn.esprit.entreprise.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Entity
@Table(name = "company_settings")
public class CompanySettings {

    @Id
    private UUID companyId;

    @Column(nullable = false, precision = 18, scale = 3)
    private BigDecimal minCashThreshold;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal concentrationPercent;

    @Column(nullable = false, precision = 18, scale = 3)
    private BigDecimal maxOutflowPerPeriod;

    protected CompanySettings() {
    }

    public CompanySettings(UUID companyId) {
        this.companyId = companyId;
    }

    public void update(
            BigDecimal minCashThreshold,
            BigDecimal concentrationPercent,
            BigDecimal maxOutflowPerPeriod) {

        this.minCashThreshold =
                minCashThreshold.setScale(3, RoundingMode.HALF_UP);

        this.concentrationPercent =
                concentrationPercent.setScale(2, RoundingMode.HALF_UP);

        this.maxOutflowPerPeriod =
                maxOutflowPerPeriod.setScale(3, RoundingMode.HALF_UP);
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public BigDecimal getMinCashThreshold() {
        return minCashThreshold;
    }

    public BigDecimal getConcentrationPercent() {
        return concentrationPercent;
    }

    public BigDecimal getMaxOutflowPerPeriod() {
        return maxOutflowPerPeriod;
    }
}
