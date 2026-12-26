package tn.esprit.tresorerie.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.tresorerie.config.RabbitMQConfig;
import tn.esprit.tresorerie.dto.event.TreasuryForecastUpdatedEvent;

@Component
public class TreasuryForecastUpdatedPublisher {

    private static final Logger logger = LoggerFactory.getLogger(TreasuryForecastUpdatedPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public TreasuryForecastUpdatedPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(TreasuryForecastUpdatedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EVENTS_EXCHANGE,
                RabbitMQConfig.TREASURY_FORECAST_UPDATED_ROUTING_KEY,
                event);
        logger.info("Événement publié sur {} avec la clé {} pour l'entreprise {}",
                RabbitMQConfig.EVENTS_EXCHANGE,
                RabbitMQConfig.TREASURY_FORECAST_UPDATED_ROUTING_KEY,
                event.companyId());
    }
}
