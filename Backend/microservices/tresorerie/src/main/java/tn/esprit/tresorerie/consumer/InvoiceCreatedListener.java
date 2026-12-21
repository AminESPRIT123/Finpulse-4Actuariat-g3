package tn.esprit.tresorerie.consumer;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.tresorerie.config.RabbitMQConfig;
import tn.esprit.tresorerie.dto.event.InvoiceCreatedEvent;
import tn.esprit.tresorerie.Services.CashMovementService;

@Component
@RequiredArgsConstructor
public class InvoiceCreatedListener {

    private final CashMovementService service;

    @RabbitListener(queues = RabbitMQConfig.INVOICE_CREATED_QUEUE)
    public void onInvoiceCreated(InvoiceCreatedEvent event) {
        service.createFromInvoice(event);
    }
}
