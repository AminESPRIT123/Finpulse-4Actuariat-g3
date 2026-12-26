package tn.esprit.risques.Services;

import feign.FeignException;
import org.slf4j.Logger;
import tn.esprit.risques.exception.ServiceUnavailableException;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.risques.Repository.ProcessedEventRepository;
import tn.esprit.risques.Repository.RiskAlertRepository;
import tn.esprit.risques.Repository.RiskEvaluationRepository;
import tn.esprit.risques.dto.CompanySettings;
import tn.esprit.risques.dto.Facture;
import tn.esprit.risques.dto.event.TreasuryForecastUpdatedEvent;
import tn.esprit.risques.entity.ProcessedEvent;
import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskEvaluation;
import tn.esprit.risques.entity.RiskStatus;
import tn.esprit.risques.feignClient.InvoiceClient;
import tn.esprit.risques.feignClient.SettingsClient;
import tn.esprit.risques.publisher.AlertPublisher;
import tn.esprit.risques.rule.RiskContext;
import tn.esprit.risques.rule.RiskRule;

import java.util.ArrayList;
import java.util.List;

@Service
public class RiskService {

    private static final Logger log = LoggerFactory.getLogger(RiskService.class);

    private final List<RiskRule> rules;
    private final SettingsClient settingsClient;
    private final InvoiceClient invoiceClient;
    private final RiskAlertRepository alertRepository;
    private final RiskEvaluationRepository evaluationRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final AlertPublisher alertPublisher;

    public RiskService(List<RiskRule> rules,
                       SettingsClient settingsClient,
                       InvoiceClient invoiceClient,
                       RiskAlertRepository alertRepository,
                       RiskEvaluationRepository evaluationRepository,
                       ProcessedEventRepository processedEventRepository,
                       AlertPublisher alertPublisher) {
        this.rules = rules;
        this.settingsClient = settingsClient;
        this.invoiceClient = invoiceClient;
        this.alertRepository = alertRepository;
        this.evaluationRepository = evaluationRepository;
        this.processedEventRepository = processedEventRepository;
        this.alertPublisher = alertPublisher;
    }

    /** Appelé par ForecastListener à chaque TreasuryForecastUpdated. */
    @Transactional
    public void handleForecast(TreasuryForecastUpdatedEvent event) {

        // idempotence : un eventId déjà traité est ignoré
        if (processedEventRepository.existsById(event.eventId())) {
            log.info("Événement {} déjà traité : ignoré", event.eventId());
            return;
        }

        // 1) seuils de l'entreprise (MS1) : si indisponibles, l'évaluation sera partielle
        CompanySettings settings = null;
        try {
            settings = settingsClient.getSettings(event.companyId());
        } catch (FeignException | ServiceUnavailableException e) {
            log.warn("Seuils indisponibles pour l'entreprise {} : {}", event.companyId(), e.getMessage());
        }

        // 2) factures échues (MS2) : si indisponibles, évaluation partielle
        List<Facture> overdue = null;
        try {
            overdue = invoiceClient.findOverdue(event.companyId());
        } catch (FeignException | ServiceUnavailableException e) {
            log.warn("Factures échues indisponibles pour l'entreprise {} : {}", event.companyId(), e.getMessage());
        }

        boolean partial = settings == null || overdue == null;
        RiskContext context = new RiskContext(event, settings, overdue);

        // 3) évaluation des 4 règles
        List<String> triggered = new ArrayList<>();
        for (RiskRule rule : rules) {
            for (RiskAlert candidate : rule.evaluate(context)) {
                if (alreadyExists(candidate)) {
                    continue;
                }
                RiskAlert saved = alertRepository.save(candidate);
                triggered.add(saved.getType().name());
                alertPublisher.publish(saved);       // RiskAlertCreated -> MS5
            }
        }

        evaluationRepository.save(new RiskEvaluation(event.companyId(), String.join(",", triggered), partial));
        processedEventRepository.save(new ProcessedEvent(event.eventId()));

        log.info("Évaluation de l'entreprise {} : {} alerte(s) créée(s), partielle = {}",
                event.companyId(), triggered.size(), partial);
    }

    // évite les doublons : une alerte par facture et type, ou une alerte non résolue par type
    private boolean alreadyExists(RiskAlert alert) {
        if (alert.getFactureId() != null) {
            return alertRepository.existsByFactureIdAndType(alert.getFactureId(), alert.getType());
        }
        return alertRepository.existsByCompanyIdAndTypeAndStatusNot(
                alert.getCompanyId(), alert.getType(), RiskStatus.RESOLVED);
    }
}