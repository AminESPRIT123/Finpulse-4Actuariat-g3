package tn.esprit.risques.publisher;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.risques.config.RabbitMQConfig;
import tn.esprit.risques.dto.event.RiskAlertCreatedEvent;
import tn.esprit.risques.entity.RiskAlert;

import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

@Service
public class AlertPublisher {

    private static final Logger log = LoggerFactory.getLogger(AlertPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public AlertPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(RiskAlert alert) {
        Instant detectedAt = alert.getDetectedAt() == null
                ? Instant.now()
                : alert.getDetectedAt().atZone(ZoneId.systemDefault()).toInstant();

        RiskAlertCreatedEvent event = new RiskAlertCreatedEvent(
                UUID.randomUUID(),
                alert.getId(),
                alert.getCompanyId(),
                alert.getType(),
                alert.getSeverity(),
                alert.getMessage(),
                detectedAt);

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE, RabbitMQConfig.ALERT_ROUTING_KEY, event);

        log.info("RiskAlertCreated publié : alerte {} ({}, {})",
                alert.getId(), alert.getType(), alert.getSeverity());
    }
}