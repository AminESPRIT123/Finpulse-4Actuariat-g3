package tn.esprit.tresorerie.consumer;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.tresorerie.config.RabbitMQConfig;
import tn.esprit.tresorerie.dto.event.PaymentRecordedEvent;
import tn.esprit.tresorerie.Services.CashMovementService;

@Component
@RequiredArgsConstructor
public class PaymentRecordedListener {

    private final CashMovementService service;

    @RabbitListener(queues = RabbitMQConfig.PAYMENT_RECORDED_QUEUE)
    public void onPaymentRecorded(PaymentRecordedEvent event) {
        service.applyPayment(event);
    }
}
