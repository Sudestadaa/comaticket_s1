package com.comaticket.consumidor.config;

import java.util.HashMap;
import java.util.Map;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_TICKETS = "tickets.queue";          // Cola 1
    public static final String QUEUE_ERRORES = "tickets.error.queue";    // Cola 2 (Errores / DLQ)
    public static final String DLX_EXCHANGE = "dlx-exchange";
    public static final String DLX_ROUTING_KEY = "dlx-routing-key";

    @Bean
    public Queue ticketsQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", DLX_EXCHANGE);
        args.put("x-dead-letter-routing-key", DLX_ROUTING_KEY);
        return new Queue(QUEUE_TICKETS, true, false, false, args);
    }

    @Bean
    public DirectExchange dlxExchange() {
        return new DirectExchange(DLX_EXCHANGE);
    }

    @Bean
    public Queue errorQueue() {
        return new Queue(QUEUE_ERRORES, true);
    }

    @Bean
    public Binding dlxBinding() {
        return BindingBuilder.bind(errorQueue()).to(dlxExchange()).with(DLX_ROUTING_KEY);
    }
}