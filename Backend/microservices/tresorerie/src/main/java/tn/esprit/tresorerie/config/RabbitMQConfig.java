package tn.esprit.tresorerie.config;

import org.springframework.amqp.core.Queue;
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
    public static final String EVENTS_EXCHANGE = "finpulse.events";
    public static final String TREASURY_FORECAST_UPDATED_ROUTING_KEY = "treasury.forecast.updated";
    public static final String TREASURY_FORECAST_UPDATED_QUEUE = "treasury.forecast.updated";

    @Bean
    public Queue invoiceCreatedQueue() {
        return new Queue(INVOICE_CREATED_QUEUE, true);
    }

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue treasuryForecastUpdatedQueue() {
        return new Queue(TREASURY_FORECAST_UPDATED_QUEUE, true);
    }

    @Bean
    public Binding treasuryForecastUpdatedBinding(
            @Qualifier("treasuryForecastUpdatedQueue") Queue queue,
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
