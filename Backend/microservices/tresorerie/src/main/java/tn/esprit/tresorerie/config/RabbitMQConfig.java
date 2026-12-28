package tn.esprit.tresorerie.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;

@Configuration
public class RabbitMQConfig {

    public static final String INVOICE_CREATED_QUEUE = "invoiceCreatedQueue";
    public static final String PAYMENT_RECORDED_QUEUE = "paymentRecordedQueue";
    public static final String EVENTS_EXCHANGE = "finpulse.events";
    public static final String TREASURY_FORECAST_UPDATED_ROUTING_KEY = "treasury.forecast.updated";

    // Queue de MS4 Risques, déclarée aussi ici pour ne rien perdre si MS3 démarre avant MS4.
    // Nom et dead-letter exchange identiques à RabbitMQConfig de MS4 (sinon RabbitMQ refuse la queue).
    public static final String RISK_FORECAST_QUEUE = "risques.forecast-events";
    public static final String DEAD_LETTER_EXCHANGE = "finpulse.dlx";

    @Bean
    public Queue invoiceCreatedQueue() {
        return new Queue(INVOICE_CREATED_QUEUE, true);
    }

    @Bean
    public Queue paymentRecordedQueue() {
        return new Queue(PAYMENT_RECORDED_QUEUE, true);
    }

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue riskForecastQueue() {
        return QueueBuilder.durable(RISK_FORECAST_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .build();
    }

    @Bean
    public Binding riskForecastBinding(
            @Qualifier("riskForecastQueue") Queue queue,
            TopicExchange eventsExchange) {
        return BindingBuilder.bind(queue)
                .to(eventsExchange)
                .with(TREASURY_FORECAST_UPDATED_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
