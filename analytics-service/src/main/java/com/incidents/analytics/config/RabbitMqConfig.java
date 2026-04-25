package com.incidents.analytics.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String EXCHANGE = "incidents.exchange";

    // Queues analytics
    public static final String QUEUE_CREATED  = "analytics.incident.created";
    public static final String QUEUE_UPDATED  = "analytics.incident.updated";
    public static final String QUEUE_RESOLVED = "analytics.incident.resolved";

    @Bean
    public TopicExchange incidentsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean public Queue queueCreated()  { return new Queue(QUEUE_CREATED,  true); }
    @Bean public Queue queueUpdated()  { return new Queue(QUEUE_UPDATED,  true); }
    @Bean public Queue queueResolved() { return new Queue(QUEUE_RESOLVED, true); }

    @Bean
    public Binding bindingCreated(Queue queueCreated, TopicExchange incidentsExchange) {
        return BindingBuilder.bind(queueCreated).to(incidentsExchange).with("incident.created");
    }

    @Bean
    public Binding bindingUpdated(Queue queueUpdated, TopicExchange incidentsExchange) {
        return BindingBuilder.bind(queueUpdated).to(incidentsExchange).with("incident.updated");
    }

    @Bean
    public Binding bindingResolved(Queue queueResolved, TopicExchange incidentsExchange) {
        return BindingBuilder.bind(queueResolved).to(incidentsExchange).with("incident.resolved");
    }

    @Bean
    public Jackson2JsonMessageConverter jsonConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory cf) {
        RabbitTemplate template = new RabbitTemplate(cf);
        template.setMessageConverter(jsonConverter());
        return template;
    }
}
