package tn.esprit.risques.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "finpulse.events";
    public static final String DLX = "finpulse.dlx";
    public static final String DLQ = "finpulse.dlq";

    // MS4 consomme
    public static final String FORECAST_QUEUE = "risques.forecast-events";
    public static final String FORECAST_ROUTING_KEY = "treasury.forecast.updated";

    // MS4 publie (file de MS5, déclarée aussi ici pour ne rien perdre)
    public static final String ALERT_QUEUE = "notifications.alert-events";
    public static final String ALERT_ROUTING_KEY = "risk.alert.created";

    @Bean
    public TopicExchange finpulseExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public FanoutExchange deadLetterExchange() {
        return new FanoutExchange(DLX, true, false);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue()).to(deadLetterExchange());
    }

    @Bean
    public Queue forecastQueue() {
        return QueueBuilder.durable(FORECAST_QUEUE).deadLetterExchange(DLX).build();
    }

    @Bean
    public Binding forecastBinding() {
        return BindingBuilder.bind(forecastQueue()).to(finpulseExchange()).with(FORECAST_ROUTING_KEY);
    }

    @Bean
    public Queue alertQueue() {
        return QueueBuilder.durable(ALERT_QUEUE).deadLetterExchange(DLX).build();
    }

    @Bean
    public Binding alertBinding() {
        return BindingBuilder.bind(alertQueue()).to(finpulseExchange()).with(ALERT_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}