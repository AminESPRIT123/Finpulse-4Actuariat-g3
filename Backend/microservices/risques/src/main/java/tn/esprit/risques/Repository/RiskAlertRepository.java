
package tn.esprit.risques.Repository;

import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskStatus;
import tn.esprit.risques.entity.RiskType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RiskAlertRepository
        extends JpaRepository<RiskAlert, Long> {

    List<RiskAlert> findByCompanyId(UUID companyId);

    List<RiskAlert> findByStatus(RiskStatus status);

    List<RiskAlert> findByType(RiskType type);

    List<RiskAlert> findByCompanyIdAndStatus(
            UUID companyId,
            RiskStatus status
    );
}
