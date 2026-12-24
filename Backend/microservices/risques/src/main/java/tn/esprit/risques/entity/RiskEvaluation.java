package tn.esprit.risques.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "risk_evaluations")
public class RiskEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private UUID companyId;
    private LocalDateTime evaluatedAt;
    private String rulesTriggered;
    private boolean partial;

    protected RiskEvaluation() {
    }

    public RiskEvaluation(UUID companyId, String rulesTriggered, boolean partial) {
        this.companyId = companyId;
        this.rulesTriggered = rulesTriggered;
        this.partial = partial;
        this.evaluatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public LocalDateTime getEvaluatedAt() { return evaluatedAt; }
    public String getRulesTriggered() { return rulesTriggered; }
    public boolean isPartial() { return partial; }
}