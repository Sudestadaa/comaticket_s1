package com.comaticket.productor.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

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
            if (ticket == null || ticket.getId() == null || ticket.getId().isBlank()) {
                throw new IllegalArgumentException("El ticket no contiene un ID válido.");
            }
            if (ticket.getPrecio() == null || ticket.getPrecio() <= 0) {
                throw new IllegalArgumentException("El precio del ticket debe ser mayor a 0.");
            }
            if (ticket.getEventoId() == null || ticket.getEventoId().isBlank()) {
                throw new IllegalArgumentException("El eventoId es obligatorio.");
            }

            String json = objectMapper.writeValueAsString(ticket);
            rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_TICKETS, json);
            return "Ticket " + ticket.getId() + " enviado correctamente a Cola 1 (" + RabbitMQConfig.QUEUE_TICKETS + ")";

        } catch (Exception e) {
            enviarAColaDeErrores(ticket, e.getMessage());
            return "Error al procesar ticket. Derivado a Cola 2 (" + RabbitMQConfig.QUEUE_ERRORES + "): " + e.getMessage();
        }
    }

    public void enviarAColaDeErrores(Object payloadOriginal, String motivoError) {
        try {
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("timestamp", LocalDateTime.now().toString());
            errorPayload.put("origen", "ms-productor");
            errorPayload.put("motivoError", motivoError);
            errorPayload.put("payloadOriginal", payloadOriginal);

            String errorJson = objectMapper.writeValueAsString(errorPayload);
            rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_ERRORES, errorJson);
            System.err.println("Mensaje enviado a Cola 2 (Errores): " + errorJson);
        } catch (Exception ex) {
            System.err.println("Error crítico al publicar en Cola 2: " + ex.getMessage());
        }
    }
}