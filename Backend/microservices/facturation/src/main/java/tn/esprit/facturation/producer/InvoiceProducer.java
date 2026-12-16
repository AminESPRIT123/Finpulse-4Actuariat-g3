package tn.esprit.facturation.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.facturation.config.RabbitMQConfig;
import tn.esprit.facturation.dto.event.InvoiceCreatedEvent;
import tn.esprit.facturation.dto.event.PaymentRecordedEvent;

/**
 * Producteur RabbitMQ de MS2 Facturation (étape E de l'atelier).
 * Publie les événements dans les queues consommées par MS3 Trésorerie.
 */
@Service
public class InvoiceProducer {

    private final RabbitTemplate rabbitTemplate;

    public InvoiceProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** Facture créée -> invoiceCreatedQueue (objet converti en JSON) */
    public void envoyerFactureCreee(InvoiceCreatedEvent event) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.INVOICE_CREATED_QUEUE, event);
        System.out.println("Événement envoyé à RabbitMQ (" + RabbitMQConfig.INVOICE_CREATED_QUEUE + ") : facture "
                + event.reference() + ", montant " + event.amount());
    }

    /** Règlement enregistré -> paymentRecordedQueue (utilisé quand l'endpoint de paiement existera) */
    public void envoyerPaiementEnregistre(PaymentRecordedEvent event) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.PAYMENT_RECORDED_QUEUE, event);
        System.out.println("Événement envoyé à RabbitMQ (" + RabbitMQConfig.PAYMENT_RECORDED_QUEUE + ") : facture "
                + event.invoiceId() + ", montant " + event.amount());
    }
}
