package tn.esprit.facturation.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Communication asynchrone (RabbitMQ) : MS2 Facturation est PRODUCTEUR.
 * Comme dans l'atelier, les messages sont envoyés directement dans une queue
 * (exchange par défaut). Le consommateur est MS3 Trésorerie.
 */
@Configuration
public class RabbitMQConfig {

    // Noms des queues partagés avec MS3 (qui doit utiliser exactement les mêmes)
    public static final String INVOICE_CREATED_QUEUE = "invoiceCreatedQueue";
    public static final String PAYMENT_RECORDED_QUEUE = "paymentRecordedQueue";

    /*
     * Dans l'atelier, la queue est déclarée côté consommateur (Candidat).
     * On la déclare AUSSI ici (même nom, durable) : si MS2 démarre avant MS3,
     * la queue existe déjà et les messages ne sont pas perdus.
     * Déclarer deux fois la même queue avec les mêmes paramètres ne pose aucun problème.
     */
    @Bean
    public Queue invoiceCreatedQueue() {
        return new Queue(INVOICE_CREATED_QUEUE, true);
    }

    @Bean
    public Queue paymentRecordedQueue() {
        return new Queue(PAYMENT_RECORDED_QUEUE, true);
    }

    /**
     * Différence avec l'atelier : on envoie un objet (événement) et non un texte,
     * car MS3 a besoin du montant, de l'échéance, etc.
     * Ce convertisseur transforme l'objet en JSON ; Spring Boot le branche
     * automatiquement sur le RabbitTemplate.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
