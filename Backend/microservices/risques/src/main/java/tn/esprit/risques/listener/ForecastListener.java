package tn.esprit.risques.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.risques.config.RabbitMQConfig;
import tn.esprit.risques.dto.event.TreasuryForecastUpdatedEvent;
import tn.esprit.risques.Services.RiskService;

@Component
public class ForecastListener {

    private static final Logger log = LoggerFactory.getLogger(ForecastListener.class);

    private final RiskService riskService;

    public ForecastListener(RiskService riskService) {
        this.riskService = riskService;
    }

    @RabbitListener(queues = RabbitMQConfig.FORECAST_QUEUE)
    public void onForecastUpdated(TreasuryForecastUpdatedEvent event) {
        log.info("TreasuryForecastUpdated reçu : entreprise {}, solde minimal {}",
                event.companyId(), event.minProjectedBalance());
        riskService.handleForecast(event);
    }
}