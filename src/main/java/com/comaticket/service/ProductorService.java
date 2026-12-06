package com.comaticket.service;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import com.comaticket.model.Ticket;

import tools.jackson.databind.ObjectMapper;

@Service
@Profile("productor")
public class ProductorService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    public void sendMessage(String message) {
        rabbitTemplate.convertAndSend("myQueue", message);
    }

    public void enviarBoletaACola(Ticket ticket) {
        try {
            String boletaJson = objectMapper.writeValueAsString(ticket);
            rabbitTemplate.convertAndSend("myQueue", boletaJson);
            System.out.println("Boleta enviada a RabbitMQ (myQueue): " + boletaJson);
        } catch (Exception e) {
            throw new RuntimeException("Error al enviar la boleta a RabbitMQ: " + e.getMessage(), e);
        }
    }
}
