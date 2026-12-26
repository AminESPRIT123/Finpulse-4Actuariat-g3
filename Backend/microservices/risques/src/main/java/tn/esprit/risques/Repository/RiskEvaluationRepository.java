package tn.esprit.risques.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.risques.entity.RiskEvaluation;

public interface RiskEvaluationRepository extends JpaRepository<RiskEvaluation, Long> {
}