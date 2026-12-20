package com.comaticket.productor.service;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.comaticket.productor.config.RabbitMQConfig;
import com.comaticket.productor.dto.TicketMessageDTO;

import tools.jackson.databind.ObjectMapper;

@Service
public class ProductorService {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public ProductorService(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public String procesarYEnviarTicket(TicketMessageDTO ticket) {
        try {
            String json = objectMapper.writeValueAsString(ticket);
            rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_TICKETS, json);
            return "Ticket " + (ticket != null ? ticket.getId() : "desconocido")
                    + " enviado a Cola 1 (" + RabbitMQConfig.QUEUE_TICKETS + ")";
        } catch (Exception e) {
            throw new RuntimeException("Error al serializar o publicar el ticket en RabbitMQ: " + e.getMessage(), e);
        }
    }
}
